package io.github.fakegeo.hook.system;

import android.net.NetworkCapabilities;
import java.lang.reflect.Method;
import org.junit.Test;
import static org.junit.Assert.*;

public class ConnectivitySignaturesTest {
    private static class Aosp29 {
        NetworkCapabilities networkCapabilitiesRestrictedForCallerPermissions(NetworkCapabilities nc, int pid, int uid) { return nc; }
    }
    private static class Mainline36 {
        NetworkCapabilities createWithLocationInfoSanitizedIfNecessaryWhenParceled(NetworkCapabilities nc, boolean include, int pid, int uid, String pkg, String tag) { return nc; }
    }
    private static class Mainline37 {
        NetworkCapabilities createWithSensitiveInfoSanitizedIfNecessaryWhenParceled(NetworkCapabilities nc, boolean include, int pid, int uid, String pkg, String tag) { return nc; }
    }
    private static class UnknownMainline37 {
        NetworkCapabilities createWithSensitiveInfoSanitizedIfNecessaryWhenParceled(NetworkCapabilities nc, boolean include, int uid, String pkg, String tag) { return nc; }
        NetworkCapabilities createWithSensitiveInfoSanitizedIfNecessaryWhenParceled(NetworkCapabilities nc, boolean include, int uid, String pkg, int pid, String tag) { return nc; }
        Object createWithSensitiveInfoSanitizedIfNecessaryWhenParceled(NetworkCapabilities nc, boolean include, int pid, int uid, String pkg, String tag) { return nc; }
    }
    private static class UnknownVendor {
        NetworkCapabilities networkCapabilitiesRestrictedForCallerPermissions(NetworkCapabilities nc, int uid, int pid, String reason) { return nc; }
        Object maybeSanitizeLocationInfoForCaller(NetworkCapabilities nc, int uid, String pkg) { return nc; }
    }
    @Test public void binderIdentityIsNotUsedForAsynchronousRecipientSelection() throws Exception {
        Method older = Aosp29.class.getDeclaredMethods()[0], current = Mainline36.class.getDeclaredMethods()[0];
        Object[] oldArgs = {null, 4500, 10316}, newArgs = {null, true, 4500, 110316, "test.app", null};
        assertTrue(CallerPolicy.application((Integer) oldArgs[ConnectivitySignatures.recipientUidIndex(older)]));
        assertTrue(CallerPolicy.application((Integer) newArgs[ConnectivitySignatures.recipientUidIndex(current)]));
        newArgs[3] = 1000;
        assertFalse(CallerPolicy.application((Integer) newArgs[ConnectivitySignatures.recipientUidIndex(current)]));
        assertFalse(CallerPolicy.application(4500));
    }
    @Test public void unknownSignaturesAndWrongReturnTypesCannotSelectAnArbitraryIntegerAsUid() {
        for (Method method : UnknownVendor.class.getDeclaredMethods())
            assertEquals(-1, ConnectivitySignatures.recipientUidIndex(method));
    }
    @Test public void android17UsesTheExplicitRecipientUidForBinderCallsAndHandlerCallbacks() {
        Method method=Mainline37.class.getDeclaredMethods()[0];
        assertEquals(3,ConnectivitySignatures.recipientUidIndex(method));
        Object[] callback={null,true,1000,10275,"com.example.recipient",null};
        assertTrue(CallerPolicy.application((Integer)callback[ConnectivitySignatures.recipientUidIndex(method)]));
        callback[2]=10275;callback[3]=1000;
        assertFalse(CallerPolicy.application((Integer)callback[ConnectivitySignatures.recipientUidIndex(method)]));
    }
    @Test public void android17RenamedFullPermissionFilterCanSatisfyProtectionWithoutTheRemovedMethod() {
        assertTrue(ConnectivitySignatures.protectsRecipients(Mainline37.class.getDeclaredMethods()[0]));
        assertTrue(ConnectivitySignatures.protectsRecipients(Aosp29.class.getDeclaredMethods()[0]));
        assertFalse(ConnectivitySignatures.protectsRecipients(Mainline36.class.getDeclaredMethods()[0]));
        for(Method method:UnknownMainline37.class.getDeclaredMethods()) {
            assertEquals(-1,ConnectivitySignatures.recipientUidIndex(method));
            assertFalse(ConnectivitySignatures.protectsRecipients(method));
        }
    }
}
