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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.naming.CompositeName;
import javax.naming.ldap.LdapName;

public class JNDIEscapeTest
{
    @ParameterizedTest
    @ValueSource( strings = {
            "cn=user,o=org",
            "cn=Smith\\, Bob,o=org",
            "cn=John \\\"Bob\\\" Smith,o=org",
            "cn=a\\\\b,o=org",
            "cn=a/b,o=org",
            "cn=a\\2fb,o=org",
            "cn=O'Brien,o=org",
    } )
    public void namesArePreserved( final String dn )
            throws Exception
    {
        final CompositeName compositeName = new CompositeName( JNDIProviderImpl.addJndiEscape( dn ) );
        Assertions.assertEquals( 1, compositeName.size() );
        Assertions.assertEquals( new LdapName( dn ), new LdapName( compositeName.get( 0 ) ) );
    }
}
