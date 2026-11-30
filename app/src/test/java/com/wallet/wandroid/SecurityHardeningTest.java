package com.wallet.wandroid;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import android.content.SharedPreferences;
import com.wallet.wandroid.data.remote.AuthInterceptor;
import com.wallet.wandroid.network.DeleteAccountRequest;
import com.wallet.wandroid.util.TokenManager;
import java.util.HashMap;
import java.util.Map;
import okhttp3.Interceptor;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.Test;

public class SecurityHardeningTest {

    @Test
    public void authInterceptor_skipsBearerHeaderOnPublicAuthPaths_andAttachesOnProtectedPaths() throws Exception {
        TokenManager tm = mock(TokenManager.class);
        when(tm.getToken()).thenReturn("stale-jwt-token");
        when(tm.isDemoMode()).thenReturn(false);

        AuthInterceptor interceptor = new AuthInterceptor(tm);

        Request loginReq = new Request.Builder()
                .url("https://api.wallet.test/api/v1/auth/login")
                .build();
        Interceptor.Chain loginChain = mockChain(loginReq);
        interceptor.intercept(loginChain);

        verify(loginChain).proceed(argThat(req -> req.header("Authorization") == null));

        Request walletReq = new Request.Builder()
                .url("https://api.wallet.test/api/v1/wallet/balance")
                .build();
        Interceptor.Chain walletChain = mockChain(walletReq);
        interceptor.intercept(walletChain);

        verify(walletChain).proceed(argThat(req -> "Bearer stale-jwt-token".equals(req.header("Authorization"))));
    }

    @Test
    public void tokenManager_passcodeUsesSaltedPbkdf2_andUpgradesLegacySha256() {
        Map<String, Object> store = new HashMap<>();
        SharedPreferences prefs = createInMemoryPrefs(store);
        TokenManager tm = TokenManager.createForTest(prefs);

        tm.setPasscode("482910");
        String stored = (String) store.get("app_passcode_hash");
        assertNotNull(stored);
        assertTrue("Expected salted PBKDF2 hash prefix", stored.startsWith("pbkdf2$"));
        assertTrue(tm.verifyPasscode("482910"));
        assertFalse(tm.verifyPasscode("000000"));

        // Legacy unsalted SHA-256 for "123456"
        store.put("app_passcode_hash", "8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92");
        assertTrue(tm.verifyPasscode("123456"));
        String upgraded = (String) store.get("app_passcode_hash");
        assertNotNull(upgraded);
        assertTrue("Legacy SHA-256 hash should upgrade to PBKDF2 upon verification", upgraded.startsWith("pbkdf2$"));
    }

    @Test
    public void deleteAccountRequest_populatesOtpCodeForSixDigitCode() {
        DeleteAccountRequest req = new DeleteAccountRequest("654321", null, null);
        assertEquals("654321", req.otpCode);
    }

    private static Interceptor.Chain mockChain(Request request) throws Exception {
        Interceptor.Chain chain = mock(Interceptor.Chain.class);
        when(chain.request()).thenReturn(request);
        when(chain.proceed(any(Request.class))).thenAnswer(inv -> {
            Request proceeded = inv.getArgument(0);
            return new Response.Builder()
                    .request(proceeded)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(ResponseBody.create("{}", null))
                    .build();
        });
        return chain;
    }

    private static SharedPreferences createInMemoryPrefs(Map<String, Object> map) {
        SharedPreferences prefs = mock(SharedPreferences.class);
        SharedPreferences.Editor editor = mock(SharedPreferences.Editor.class);

        when(prefs.edit()).thenReturn(editor);
        when(prefs.getString(anyString(), any())).thenAnswer(inv -> {
            String k = inv.getArgument(0);
            String def = inv.getArgument(1);
            return map.containsKey(k) ? (String) map.get(k) : def;
        });
        when(prefs.getInt(anyString(), anyInt())).thenAnswer(inv -> {
            String k = inv.getArgument(0);
            int def = inv.getArgument(1);
            return map.containsKey(k) ? (Integer) map.get(k) : def;
        });

        when(editor.putString(anyString(), any())).thenAnswer(inv -> {
            map.put(inv.getArgument(0), inv.getArgument(1));
            return editor;
        });
        when(editor.putInt(anyString(), anyInt())).thenAnswer(inv -> {
            map.put(inv.getArgument(0), inv.getArgument(1));
            return editor;
        });
        when(editor.remove(anyString())).thenAnswer(inv -> {
            map.remove(inv.getArgument(0));
            return editor;
        });
        when(editor.clear()).thenAnswer(inv -> {
            map.clear();
            return editor;
        });

        return prefs;
    }
}
