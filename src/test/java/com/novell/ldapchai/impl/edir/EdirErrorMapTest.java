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

package com.novell.ldapchai.impl.edir;

import com.novell.ldapchai.exception.ChaiError;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

public class EdirErrorMapTest
{
    @ParameterizedTest
    @CsvSource( {
            "nmas error -216, PASSWORD_TOO_SHORT",
            "nmas error -215, PASSWORD_PREVIOUSLYUSED",
            "NDS error: bindery locked (-254), UNKNOWN",
            "NDS error: log account expired (-220), ACCOUNT_EXPIRED",
            "nmas error -16000, PASSWORD_TOO_LONG",
            "nmas error -16099, UNKNOWN",
            "NDS error: unlisted (-6030), UNKNOWN",
            "NDS error: no such attribute (-603), NO_SUCH_ATTRIBUTE",
            "NDS error: failed authentication (-669), FAILED_AUTHENTICATION",
    } )
    public void errorForMessage( final String message, final ChaiError error )
    {
        Assertions.assertEquals( error, EdirErrorMap.instance().errorForMessage( message ) );
    }
}
