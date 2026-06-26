package com.wallet.wandroid.util;

import android.os.Handler;
import android.os.Looper;

public class CountdownManager {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable runnable;
    private final Callback callback;
    private int remainingSeconds;

    public interface Callback {
        void onTick(int secondsRemaining);
        void onExpire();
    }

    public CountdownManager(Callback callback) {
        this.callback = callback;
        this.runnable = new Runnable() {
            @Override
            public void run() {
                if (remainingSeconds <= 0) {
                    callback.onExpire();
                    start();
                } else {
                    callback.onTick(remainingSeconds);
                    remainingSeconds--;
                    handler.postDelayed(this, 1000);
                }
            }
        };
    }

    /**
     * Sincroniza la cuenta regresiva con los límites del ciclo de 30 segundos
     * para que coincida exactamente con la regeneración del TOTP.
     */
    public void start() {
        handler.removeCallbacks(runnable);
        long currentUnixTime = System.currentTimeMillis() / 1000L;
        remainingSeconds = 30 - (int) (currentUnixTime % 30);
        
        callback.onTick(remainingSeconds);
        remainingSeconds--;
        
        handler.postDelayed(runnable, 1000);
    }

    /**
     * Detiene la cuenta regresiva.
     */
    public void stop() {
        handler.removeCallbacks(runnable);
    }
}
