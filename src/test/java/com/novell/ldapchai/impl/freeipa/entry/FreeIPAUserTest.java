/*
 * LDAP Chai API
 * Copyright (c) 2006-2017 Novell, Inc.
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 2.1 of the License, or (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA  02111-1307  USA
 */

package com.novell.ldapchai.impl.freeipa.entry;

import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class FreeIPAUserTest
{
    private static String timestamp( final int secondsAgo )
    {
        return DateTimeFormatter.ofPattern( "yyyyMMddHHmmss'Z'" ).withZone( ZoneOffset.UTC ).format( Instant.now().minusSeconds( secondsAgo ) );
    }

    private static boolean isLocked( final String maxFailures, final String lockoutDuration, final Integer failedSecondsAgo, final Integer unlockedSecondsAgo )
            throws Exception
    {
        final Map<String, String> attributes = new HashMap<>();
        attributes.put( "krbPwdPolicyReference", "cn=policy" );
        attributes.put( "krbPwdMaxFailure", maxFailures );
        attributes.put( "krbPwdLockoutDuration", lockoutDuration );
        attributes.put( "krbLoginFailedCount", "6" );
        attributes.put( "krbLastFailedAuth", failedSecondsAgo == null ? null : timestamp( failedSecondsAgo ) );
        attributes.put( "krbLastAdminUnlock", unlockedSecondsAgo == null ? null : timestamp( unlockedSecondsAgo ) );

        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "readStringAttribute", args -> attributes.get( ( String ) args[1] ) );
        handlers.put( "readStringAttributes", args -> new HashMap<>( attributes ) );
        handlers.put( "readMultiStringAttribute", args -> Collections.singleton( "top" ) );
        return MockProvider.newProvider( DirectoryVendor.FREEIPA, handlers ).getEntryFactory().newChaiUser( "cn=user" ).isPasswordLocked();
    }

    @Test
    public void lockedAfterTooManyFailures()
            throws Exception
    {
        Assertions.assertTrue( isLocked( "6", "600", 60, null ) );
        Assertions.assertTrue( isLocked( "6", "0", 86400, null ) );
        Assertions.assertTrue( isLocked( "6", "600", 60, 120 ) );
    }

    @Test
    public void notLocked()
            throws Exception
    {
        Assertions.assertFalse( isLocked( "7", "600", 60, null ) );
        Assertions.assertFalse( isLocked( "0", "600", 60, null ) );
        Assertions.assertFalse( isLocked( "6", "600", 1200, null ) );
        Assertions.assertFalse( isLocked( "6", "600", 60, 30 ) );
        Assertions.assertFalse( isLocked( "6", "600", null, null ) );
    }
}
