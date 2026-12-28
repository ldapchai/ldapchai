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

import com.novell.ldapchai.ChaiEntryFactory;
import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GroupImplTest
{
    @Test
    public void onlyGroupIsModified()
            throws Exception
    {
        final List<String> modifications = new ArrayList<>();
        final MockProvider.Handler handler = args ->
        {
            modifications.add( args[0] + " " + args[1] );
            return null;
        };
        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "writeStringAttribute", handler );
        handlers.put( "deleteStringAttributeValue", handler );
        final ChaiEntryFactory entryFactory = MockProvider.newProvider( DirectoryVendor.ACTIVE_DIRECTORY, handlers ).getEntryFactory();

        entryFactory.newChaiGroup( "cn=group" ).addMember( entryFactory.newChaiUser( "cn=user" ) );
        entryFactory.newChaiGroup( "cn=group" ).removeMember( entryFactory.newChaiUser( "cn=user" ) );
        Assertions.assertEquals( Arrays.asList( "cn=group member", "cn=group member" ), modifications );
    }
}
