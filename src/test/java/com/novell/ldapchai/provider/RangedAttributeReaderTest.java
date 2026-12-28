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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

class RangedAttributeReaderTest
{
    private final List<String> requests = new ArrayList<>();
    private final Map<String, Map<String, Set<String>>> responses = new HashMap<>();

    private Set<String> read( final String name )
            throws Exception
    {
        return RangedAttributeReader.readAllValues( name, requestName ->
        {
            requests.add( requestName );
            return responses.getOrDefault( requestName, Collections.emptyMap() );
        } );
    }

    private void addResponse( final String requestName, final String responseName, final String... values )
    {
        responses.computeIfAbsent( requestName, key -> new HashMap<>() ).put( responseName, new HashSet<>( Arrays.asList( values ) ) );
    }

    @Test
    void allRangesAreRead()
            throws Exception
    {
        addResponse( "member", "member" );
        addResponse( "member", "member;range=0-1", "a", "b" );
        addResponse( "member;range=2-*", "member;Range=2-3", "c", "d" );
        addResponse( "member;range=4-*", "member;range=4-*", "e" );

        Assertions.assertEquals( new HashSet<>( Arrays.asList( "a", "b", "c", "d", "e" ) ), read( "member" ) );
        Assertions.assertEquals( Arrays.asList( "member", "member;range=2-*", "member;range=4-*" ), requests );
    }

    @Test
    void attributeWithoutRangeIsReadOnce()
            throws Exception
    {
        addResponse( "member", "MEMBER", "a", "b" );
        addResponse( "member", "memberOf", "x" );

        Assertions.assertEquals( new HashSet<>( Arrays.asList( "a", "b" ) ), read( "member" ) );
        Assertions.assertEquals( 1, requests.size() );
        Assertions.assertEquals( Collections.emptySet(), read( "other" ) );
    }

    @Test
    void requestedRangeIsNotExtended()
            throws Exception
    {
        addResponse( "member;range=0-1", "member;range=0-1", "a", "b" );
        Assertions.assertEquals( new HashSet<>( Arrays.asList( "a", "b" ) ), read( "member;range=0-1" ) );
        Assertions.assertEquals( 1, requests.size() );
    }

    @Test
    void invalidRangesAreRejected()
    {
        addResponse( "member", "member;range=0-1", "a", "b" );
        addResponse( "member;range=2-*", "member;range=0-1", "a", "b" );
        Assertions.assertThrows( ChaiOperationException.class, () -> read( "member" ) );

        addResponse( "url", "url;range=0-x", "a" );
        Assertions.assertThrows( ChaiOperationException.class, () -> read( "url" ) );
    }
}
