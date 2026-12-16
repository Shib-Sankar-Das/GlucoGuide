package com.faltenreich.diaguard.shared.security;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DiaryAccessTest {

    @Test
    public void signedOutUsersAreRejected() {
        assertEquals(DiaryAccess.Result.SIGNED_OUT, DiaryAccess.decide(null, null));
        assertEquals(DiaryAccess.Result.SIGNED_OUT, DiaryAccess.decide(null, "alice"));
    }

    @Test
    public void onlyTheOwnerIsGranted() {
        assertEquals(DiaryAccess.Result.GRANTED, DiaryAccess.decide("alice", null));
        assertEquals(DiaryAccess.Result.GRANTED, DiaryAccess.decide("alice", "alice"));
        assertEquals(DiaryAccess.Result.OTHER_ACCOUNT, DiaryAccess.decide("bob", "alice"));
    }
}
