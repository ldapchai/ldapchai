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

package com.novell.ldapchai.provider;

import org.apache.directory.api.ldap.model.entry.Entry;
import org.apache.directory.api.ldap.model.entry.Modification;
import org.apache.directory.api.ldap.model.entry.ModificationOperation;
import org.apache.directory.api.ldap.model.message.ModifyRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Collections;

class ApacheLdapProviderImplTest
{
    @Test
    void addRequestContainsEntry()
            throws Exception
    {
        final Entry entry = ApacheLdapProviderImpl.makeAddRequest(
                "cn=Smith\\, Bob,o=org",
                Collections.singleton( "inetOrgPerson" ),
                Collections.singletonMap( "sn", "Smith" ) ).getEntry();

        Assertions.assertEquals( "cn=Smith\\, Bob,o=org", entry.getDn().getName() );
        Assertions.assertTrue( entry.contains( "objectClass", "inetOrgPerson" ) );
        Assertions.assertTrue( entry.contains( "sn", "Smith" ) );
        Assertions.assertTrue( entry.contains( "cn", "Smith, Bob" ) );
    }

    @Test
    void addRequestDoesNotDuplicateNamingAttribute()
            throws Exception
    {
        final Entry entry = ApacheLdapProviderImpl.makeAddRequest(
                "cn=bob,o=org",
                Collections.singleton( "inetOrgPerson" ),
                Collections.singletonMap( "cn", "Bob" ) ).getEntry();

        Assertions.assertEquals( 1, entry.get( "cn" ).size() );
        Assertions.assertTrue( entry.contains( "cn", "Bob" ) );
    }

    @Test
    void deleteSingleValue()
            throws Exception
    {
        final Modification modification = getOnlyModification( ApacheLdapProviderImpl.makeDeleteValueRequest( "cn=bob,o=org", "mail", "a@example.org" ) );
        Assertions.assertEquals( ModificationOperation.REMOVE_ATTRIBUTE, modification.getOperation() );
        Assertions.assertEquals( 1, modification.getAttribute().size() );
        Assertions.assertTrue( modification.getAttribute().contains( "a@example.org" ) );
    }

    @Test
    void deleteEntireAttribute()
            throws Exception
    {
        final Modification modification = getOnlyModification( ApacheLdapProviderImpl.makeDeleteValueRequest( "cn=bob,o=org", "mail", null ) );
        Assertions.assertEquals( ModificationOperation.REMOVE_ATTRIBUTE, modification.getOperation() );
        Assertions.assertEquals( "mail", modification.getAttribute().getUpId() );
        Assertions.assertEquals( 0, modification.getAttribute().size() );
    }

    private static Modification getOnlyModification( final ModifyRequest modifyRequest )
    {
        Assertions.assertEquals( 1, modifyRequest.getModifications().size() );
        return modifyRequest.getModifications().iterator().next();
    }
}
