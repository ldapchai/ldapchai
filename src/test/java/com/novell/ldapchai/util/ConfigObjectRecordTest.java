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

package com.novell.ldapchai.util;

import com.novell.ldapchai.ChaiEntry;
import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ConfigObjectRecordTest
{
    @Test
    public void otherAttributeValuesAreIgnored()
            throws Exception
    {
        final Set<String> values = new LinkedHashSet<>( Arrays.asList( "ABC-123", "0002#.#.#payload" ) );
        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "readMultiStringAttribute", args -> values );
        handlers.put( "replaceStringAttribute", args ->
        {
            values.remove( ( String ) args[2] );
            values.add( ( String ) args[3] );
            return null;
        } );
        final ChaiEntry entry = MockProvider.newProvider( DirectoryVendor.GENERIC, handlers ).getEntryFactory().newChaiEntry( "cn=user" );

        final List<ConfigObjectRecord> records = ConfigObjectRecord.readRecordFromLDAP( entry, "carLicense", "0002", null, null );
        Assertions.assertEquals( 1, records.size() );
        Assertions.assertEquals( "payload", records.get( 0 ).getPayload() );

        records.get( 0 ).updatePayload( "updated" );
        Assertions.assertEquals( new LinkedHashSet<>( Arrays.asList( "ABC-123", "0002#.#.#updated" ) ), values );
    }
}
