/*
Purpose: Verify role badge labels for SavedAccount entries.
Classes: SavedAccountTest.
*/
package com.gigbycity.app;

import com.gigbycity.app.model.SavedAccount;
import com.gigbycity.app.model.UserProfile;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SavedAccountTest {
    @Test
    public void testRoleLabels() {
        UserProfile fan = new UserProfile();
        fan.role = "user";
        assertEquals("FAN", new SavedAccount("1", "tok", fan, false, 1L).roleLabel());

        UserProfile artist = new UserProfile();
        artist.role = "artist";
        assertEquals("ARTIST", new SavedAccount("2", "tok", artist, false, 1L).roleLabel());

        UserProfile host = new UserProfile();
        host.role = "organizer";
        assertEquals("HOST", new SavedAccount("3", "tok", host, false, 1L).roleLabel());

        assertEquals("RE-LOGIN", new SavedAccount("3", "", host, true, 1L).roleLabel());
    }
}
