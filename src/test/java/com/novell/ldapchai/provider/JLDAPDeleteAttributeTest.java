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

import com.novell.ldap.LDAPModification;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class JLDAPDeleteAttributeTest
{
    @Test
    void deleteWithAndWithoutValue()
    {
        final LDAPModification all = JLDAPProviderImpl.makeDeleteModification( "description", null );
        Assertions.assertEquals( LDAPModification.DELETE, all.getOp() );
        Assertions.assertEquals( "description", all.getAttribute().getName() );
        Assertions.assertEquals( 0, all.getAttribute().size() );

        final LDAPModification one = JLDAPProviderImpl.makeDeleteModification( "description", "value" );
        Assertions.assertArrayEquals( new String[] {"value"}, one.getAttribute().getStringValueArray() );
    }
}
