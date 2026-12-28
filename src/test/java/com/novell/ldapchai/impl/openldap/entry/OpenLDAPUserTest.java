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

import com.novell.ldapchai.ChaiConstant;
import com.novell.ldapchai.ChaiUser;
import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class OpenLDAPUserTest
{
    private static ChaiUser newUser( final String maxAge )
            throws Exception
    {
        final Map<String, String> attributes = new HashMap<>();
        attributes.put( ChaiConstant.ATTR_OPENLDAP_PASSWORD_CHANGED_TIME, "20200101000000Z" );
        attributes.put( ChaiConstant.ATTR_OPENLDAP_PASSWORD_SUB_ENTRY, "cn=policy" );
        if ( maxAge != null )
        {
            attributes.put( ChaiConstant.ATTR_OPENLDAP_PASSWORD_POLICY_MAX_PASSWORD_AGE, maxAge );
        }

        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "readStringAttribute", args -> attributes.get( ( String ) args[1] ) );
        handlers.put( "readStringAttributes", args -> new HashMap<>( attributes ) );
        handlers.put( "readMultiStringAttribute", args -> Collections.singleton( "top" ) );
        return MockProvider.newProvider( DirectoryVendor.OPEN_LDAP, handlers ).getEntryFactory().newChaiUser( "cn=user" );
    }

    @Test
    public void passwordWithoutMaximumAgeDoesNotExpire()
            throws Exception
    {
        Assertions.assertNull( newUser( null ).readPasswordExpirationDate() );
        Assertions.assertNull( newUser( "0" ).readPasswordExpirationDate() );
        Assertions.assertFalse( newUser( "0" ).isPasswordExpired() );
    }

    @Test
    public void passwordWithMaximumAgeExpires()
            throws Exception
    {
        Assertions.assertEquals( Instant.parse( "2020-01-01T01:00:00Z" ), newUser( "3600" ).readPasswordExpirationDate() );
        Assertions.assertTrue( newUser( "3600" ).isPasswordExpired() );
    }
}
