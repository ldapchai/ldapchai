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

package com.novell.ldapchai.impl.ad.entry;

import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Collections;

class AccountEnabledTest
{
    private static boolean isAccountEnabled( final String userAccountControl )
            throws Exception
    {
        return MockProvider.newProvider( DirectoryVendor.ACTIVE_DIRECTORY,
                Collections.singletonMap( "readStringAttribute", args -> "userAccountControl".equals( args[1] ) ? userAccountControl : null ) )
                .getEntryFactory().newChaiUser( "cn=user,dc=example,dc=com" ).isAccountEnabled();
    }

    @Test
    void accountEnabled()
            throws Exception
    {
        Assertions.assertTrue( isAccountEnabled( "512" ) );
        Assertions.assertTrue( isAccountEnabled( "66048" ) );
        Assertions.assertTrue( isAccountEnabled( null ) );
        Assertions.assertFalse( isAccountEnabled( "514" ) );
        Assertions.assertFalse( isAccountEnabled( "66050" ) );
    }
}
