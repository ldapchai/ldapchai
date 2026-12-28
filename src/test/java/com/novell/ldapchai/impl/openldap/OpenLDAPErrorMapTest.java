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

package com.novell.ldapchai.impl.openldap;

import com.novell.ldapchai.exception.ChaiError;
import com.novell.ldapchai.exception.ChaiErrors;
import com.novell.ldapchai.exception.ChaiOperationException;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class OpenLDAPErrorMapTest
{
    @ParameterizedTest
    @CsvSource( {
            "[LDAP: error code 3 - Timelimit Exceeded], UNKNOWN, false, false",
            "[LDAP: error code 16 - modify/delete: no such value], NO_SUCH_ATTRIBUTE, true, false",
            "[LDAP: error code 32 - No Such Object], NO_SUCH_ENTRY, true, false",
            "[LDAP: error code 34 - invalid DN], UNKNOWN, true, false",
            "[LDAP: error code 49 - Invalid Credentials], FAILED_AUTHENTICATION, true, true",
            "[LDAP: error code 50 - no write access to parent], NO_ACCESS, true, false",
            "[LDAP: error code 50 - Operations are restricted to bind/unbind/abandon/StartTLS/modify password], NEW_PASSWORD_REQUIRED, true, true",
            "[LDAP: error code 53 - unwilling to perform], UNKNOWN, true, false",
            "connection to server 10.3.0.3 port 389, UNKNOWN, true, false",
    } )
    public void errorForMessage( final String message, final ChaiError error, final boolean permanent, final boolean authentication )
    {
        final OpenLDAPErrorMap errorMap = OpenLDAPErrorMap.instance();
        Assertions.assertEquals( error, errorMap.errorForMessage( message ) );
        Assertions.assertEquals( permanent, errorMap.isPermanent( message ) );
        Assertions.assertEquals( authentication, errorMap.isAuthenticationRelated( message ) );

        // every vendor error map is consulted for each message
        Assertions.assertEquals( error, ChaiErrors.getErrorForMessage( message ) );
        Assertions.assertEquals( permanent, ChaiOperationException.forErrorMessage( message ).isPermanent() );
    }
}
