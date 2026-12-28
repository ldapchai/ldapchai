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

package com.novell.ldapchai.impl;

import com.novell.ldapchai.ChaiUser;
import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class AbstractChaiUserTest
{
    @Test
    public void relatedUsersAreReadFromTheirOwnAttributes()
            throws Exception
    {
        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "readStringAttribute", args -> "cn=" + args[1] );
        handlers.put( "readMultiStringAttribute", args -> Collections.singleton( "cn=" + args[1] ) );
        final ChaiUser user = MockProvider.newProvider( DirectoryVendor.GENERIC, handlers ).getEntryFactory().newChaiUser( "cn=user" );

        Assertions.assertEquals( "cn=manager", user.getManager().getEntryDN() );
        Assertions.assertEquals( "cn=assistant", user.getAssistant().getEntryDN() );
        Assertions.assertEquals( "cn=directReports", user.getDirectReports().iterator().next().getEntryDN() );
    }
}
