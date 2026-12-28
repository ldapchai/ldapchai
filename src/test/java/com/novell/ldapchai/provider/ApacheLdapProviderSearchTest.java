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

import com.novell.ldapchai.exception.ChaiOperationException;
import com.novell.ldapchai.util.SearchHelper;
import org.apache.directory.api.ldap.model.cursor.SearchCursor;
import org.apache.directory.api.ldap.model.entry.DefaultEntry;
import org.apache.directory.api.ldap.model.entry.Entry;
import org.apache.directory.api.ldap.model.message.ResultCodeEnum;
import org.apache.directory.api.ldap.model.message.SearchRequest;
import org.apache.directory.api.ldap.model.message.SearchResultDone;
import org.apache.directory.api.ldap.model.message.SearchResultDoneImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;

public class ApacheLdapProviderSearchTest
{
    private static SearchCursor newCursor( final ResultCodeEnum resultCode, final String message, final Entry... entries )
    {
        final Iterator<Entry> iterator = Arrays.asList( entries ).iterator();
        final SearchResultDone searchResultDone = new SearchResultDoneImpl( 1 );
        searchResultDone.getLdapResult().setResultCode( resultCode );
        searchResultDone.getLdapResult().setDiagnosticMessage( message );
        return ( SearchCursor ) Proxy.newProxyInstance( ApacheLdapProviderSearchTest.class.getClassLoader(), new Class<?>[] {SearchCursor.class},
                ( proxy, method, args ) ->
                {
                    switch ( method.getName() )
                    {
                        case "next":
                            return iterator.hasNext();

                        case "isEntry":
                            return true;

                        case "getEntry":
                            return iterator.next();

                        case "getSearchResultDone":
                            return searchResultDone;

                        default:
                            throw new UnsupportedOperationException( method.getName() );
                    }
                } );
    }

    @Test
    public void searchRequest()
            throws Exception
    {
        final SearchHelper searchHelper = new SearchHelper();
        searchHelper.setFilter( "(cn=*)" );
        searchHelper.setTimeLimit( 1500 );
        searchHelper.setAttributes( Collections.singleton( "givenName" ) );

        final SearchRequest searchRequest = ApacheLdapProviderImpl.makeSearchRequest( "o=org", searchHelper );
        Assertions.assertEquals( Collections.singletonList( "givenName" ), searchRequest.getAttributes() );
        Assertions.assertEquals( 2, searchRequest.getTimeLimit() );

        searchHelper.setAttributes( Collections.emptySet() );
        Assertions.assertEquals( Collections.singletonList( "1.1" ), ApacheLdapProviderImpl.makeSearchRequest( "o=org", searchHelper ).getAttributes() );
    }

    @Test
    public void failedSearchIsReported()
    {
        final ChaiOperationException exception = Assertions.assertThrows( ChaiOperationException.class,
                () -> ApacheLdapProviderImpl.readEntries( newCursor( ResultCodeEnum.NO_SUCH_OBJECT, "" ) ) );
        Assertions.assertTrue( exception.getMessage().startsWith( "[LDAP: error code 32 - " ) );
    }

    @Test
    public void sizeLimitReturnsPartialResult()
            throws Exception
    {
        Assertions.assertEquals( 1, ApacheLdapProviderImpl.readEntries( newCursor( ResultCodeEnum.SIZE_LIMIT_EXCEEDED, "", new DefaultEntry( "o=org" ) ) ).size() );
    }
}
