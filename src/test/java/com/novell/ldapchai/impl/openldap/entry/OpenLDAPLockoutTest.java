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

package com.novell.ldapchai.impl.openldap.entry;

import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.exception.ChaiError;
import com.novell.ldapchai.exception.ChaiOperationException;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

class OpenLDAPLockoutTest
{
    private static final String USER_DN = "cn=user,o=org";
    private static final String POLICY_DN = "cn=policy,o=org";

    private static String secondsAgo( final int seconds )
    {
        return new OpenLDAPVendorFactory().instantToString( Instant.now().minusSeconds( seconds ) );
    }

    private static boolean isPasswordLocked( final String lockedTime, final MockProvider.Handler lockoutDuration )
            throws Exception
    {
        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "readStringAttributes", args -> USER_DN.equals( args[0] ) && lockedTime != null
                ? Collections.singletonMap( "pwdAccountLockedTime", lockedTime )
                : Collections.emptyMap() );
        handlers.put( "readMultiStringAttribute", args -> Collections.singleton( "top" ) );
        handlers.put( "readStringAttribute", args ->
        {
            if ( "pwdPolicySubentry".equals( args[1] ) )
            {
                return POLICY_DN;
            }
            return "pwdLockoutDuration".equals( args[1] ) ? lockoutDuration.invoke( args ) : null;
        } );
        return MockProvider.newProvider( DirectoryVendor.OPEN_LDAP, handlers ).getEntryFactory().newChaiUser( USER_DN ).isPasswordLocked();
    }

    @Test
    void lockoutDuration()
            throws Exception
    {
        Assertions.assertFalse( isPasswordLocked( null, args -> "300" ) );
        Assertions.assertTrue( isPasswordLocked( secondsAgo( 60 ), args -> "300" ) );
        Assertions.assertFalse( isPasswordLocked( secondsAgo( 600 ), args -> "300" ) );
    }

    @Test
    void lockedUntilReset()
            throws Exception
    {
        Assertions.assertTrue( isPasswordLocked( secondsAgo( 600 ), args -> "0" ) );
        Assertions.assertTrue( isPasswordLocked( secondsAgo( 600 ), args -> null ) );
        Assertions.assertTrue( isPasswordLocked( "000001010000Z", args -> "300" ) );
    }

    @Test
    void unknownDurationIsLocked()
            throws Exception
    {
        Assertions.assertTrue( isPasswordLocked( secondsAgo( 600 ), args -> "invalid" ) );
        Assertions.assertTrue( isPasswordLocked( secondsAgo( 600 ), args ->
        {
            throw new ChaiOperationException( "no access", ChaiError.NO_ACCESS );
        } ) );
    }
}
