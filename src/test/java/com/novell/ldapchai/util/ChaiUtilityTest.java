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

import com.novell.ldapchai.ChaiEntryFactory;
import com.novell.ldapchai.ChaiGroup;
import com.novell.ldapchai.provider.ChaiProvider;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

class ChaiUtilityTest
{
    @Test
    void createGroupWithMembers()
            throws Exception
    {
        final List<String> calls = new ArrayList<>();
        final ChaiProvider provider = (ChaiProvider) Proxy.newProxyInstance(
                ChaiProvider.class.getClassLoader(),
                new Class<?>[] {ChaiProvider.class},
                ( proxy, method, args ) ->
                {
                    if ( "getEntryFactory".equals( method.getName() ) )
                    {
                        return ChaiEntryFactory.newChaiFactory( (ChaiProvider) proxy );
                    }
                    if ( "getDirectoryVendor".equals( method.getName() ) )
                    {
                        return DirectoryVendor.GENERIC;
                    }
                    calls.add( method.getName() + Arrays.toString( args ) );
                    return null;
                } );

        final ChaiGroup group = ChaiUtility.createGroup( "ou=groups,o=org", "Sales, West", Arrays.asList( "cn=a,o=org", "cn=b,o=org" ), provider );

        final String expectedDN = "cn=Sales\\, West,ou=groups,o=org";
        Assertions.assertEquals( expectedDN, group.getEntryDN() );
        Assertions.assertEquals( 2, calls.size(), calls.toString() );
        Assertions.assertTrue( calls.get( 0 ).startsWith( "createEntry[" + expectedDN + ", groupOfNames, " ), calls.get( 0 ) );
        Assertions.assertTrue( calls.get( 0 ).contains( "member=cn=a,o=org" ), calls.get( 0 ) );
        Assertions.assertTrue( calls.get( 0 ).contains( "cn=Sales, West" ), calls.get( 0 ) );
        Assertions.assertTrue( calls.get( 1 ).startsWith( "writeStringAttribute[" + expectedDN + ", member, [cn=b,o=org]" ), calls.get( 1 ) );
    }
}
