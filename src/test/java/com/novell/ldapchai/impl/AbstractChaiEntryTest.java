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

import com.novell.ldapchai.ChaiEntry;
import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.util.Arrays;
import java.util.Collections;

public class AbstractChaiEntryTest
{
    @Test
    public void readNetAddressAttribute()
            throws Exception
    {
        final byte[][] values = {
                {'9', '#', 2, 12, 10, 0, 0, 1},
                {'9', '#', 2, 12, ( byte ) 192, ( byte ) 168, 1, ( byte ) 200},
        };
        final ChaiEntry entry = MockProvider.newProvider( DirectoryVendor.EDIRECTORY, Collections.singletonMap( "readMultiByteAttribute", args -> values ) )
                .getEntryFactory().newChaiEntry( "cn=user" );

        Assertions.assertEquals(
                Arrays.asList( InetAddress.getByName( "10.0.0.1" ), InetAddress.getByName( "192.168.1.200" ) ),
                entry.readNetAddressAttribute( "networkAddress" ) );
    }
}
