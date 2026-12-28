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

package com.novell.ldapchai.impl.directoryServer389.entry;

import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Collections;

class DirectoryServer389LockoutTest
{
    private static boolean isPasswordLocked( final String accountUnlockTime )
            throws Exception
    {
        return MockProvider.newProvider( DirectoryVendor.DIRECTORY_SERVER_389,
                Collections.singletonMap( "readStringAttribute", args -> "accountUnlockTime".equals( args[1] ) ? accountUnlockTime : null ) )
                .getEntryFactory().newChaiUser( "cn=user,o=org" ).isPasswordLocked();
    }

    @Test
    void passwordLocked()
            throws Exception
    {
        Assertions.assertFalse( isPasswordLocked( null ) );
        Assertions.assertFalse( isPasswordLocked( "20200101000000Z" ) );
        Assertions.assertTrue( isPasswordLocked( "29990101000000Z" ) );
        Assertions.assertTrue( isPasswordLocked( "19700101000000Z" ) );
    }
}
