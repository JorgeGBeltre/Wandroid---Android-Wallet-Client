package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.ResolveRetResponse;
import com.wallet.wandroid.network.SendCryptoRequest;
import com.wallet.wandroid.network.SendCryptoResponse;

/**
 * Remote calls for the safetix RET P2P transfer flow.
 */
public interface RetRemoteDataSource {

    /** Fire-and-forget publish of the receiver's current RET (failures are logged, not surfaced). */
    void registerRet(String ret);

    /** Resolve a scanned RET to the recipient's address on the given network. */
    LiveData<Resource<ResolveRetResponse>> resolveRet(String ret, String blockchainNetwork);

    /** Request the one-time code needed to confirm a transfer. */
    LiveData<Resource<Void>> requestSendOtp();

    /** Broadcast the transfer. */
    LiveData<Resource<SendCryptoResponse>> sendCrypto(SendCryptoRequest request);

    /** Broadcast the transfer with an explicit idempotency key. */
    default LiveData<Resource<SendCryptoResponse>> sendCrypto(String idempotencyKey, SendCryptoRequest request) {
        return sendCrypto(request);
    }
}
