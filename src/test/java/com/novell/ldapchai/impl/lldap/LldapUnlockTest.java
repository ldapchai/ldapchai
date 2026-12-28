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

package com.novell.ldapchai.impl.lldap;

import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class LldapUnlockTest
{
    private static List<Object> unlock( final String lockedTime )
            throws Exception
    {
        final List<Object> deleted = new ArrayList<>();
        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "readStringAttribute", args -> "pwdAccountLockedTime".equals( args[1] ) ? lockedTime : null );
        handlers.put( "deleteStringAttributeValue", args ->
        {
            deleted.addAll( Arrays.asList( args ) );
            return null;
        } );
        MockProvider.newProvider( DirectoryVendor.LLDAP, handlers ).getEntryFactory().newChaiUser( "uid=user,ou=people,dc=example,dc=org" ).unlockPassword();
        return deleted;
    }

    @Test
    void unlockPassword()
            throws Exception
    {
        Assertions.assertEquals( Arrays.asList( "uid=user,ou=people,dc=example,dc=org", "pwdAccountLockedTime", null ), unlock( "20200101000000Z" ) );
        Assertions.assertEquals( Collections.emptyList(), unlock( null ) );
    }
}
