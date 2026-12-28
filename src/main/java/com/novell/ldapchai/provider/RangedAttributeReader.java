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

import com.novell.ldapchai.exception.ChaiError;
import com.novell.ldapchai.exception.ChaiOperationException;
import com.novell.ldapchai.exception.ChaiUnavailableException;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads all values of an attribute from servers that limit the number of values in a response.  Active Directory returns
 * the first values of a large attribute as {@code member;range=0-1499}, and the client has to request the remaining values.
 */
final class RangedAttributeReader
{
    private static final String RANGE_OPTION = ";range=";
    private static final String RANGE_END = "*";

    private RangedAttributeReader()
    {
    }

    /**
     * Reads one attribute of an entry, and returns the values by the attribute names used in the response.
     */
    interface AttributeReader
    {
        Map<String, Set<String>> read( String attributeName )
                throws ChaiOperationException, ChaiUnavailableException;
    }

    static Set<String> readAllValues( final String attributeName, final AttributeReader reader )
            throws ChaiOperationException, ChaiUnavailableException
    {
        final Set<String> results = new LinkedHashSet<>();
        final String rangePrefix = ( attributeName + RANGE_OPTION ).toLowerCase( Locale.ROOT );

        int nextStart = 0;
        String requestName = attributeName;
        while ( requestName != null )
        {
            final Map<String, Set<String>> response = reader.read( requestName );
            requestName = null;

            for ( final Map.Entry<String, Set<String>> entry : response.entrySet() )
            {
                final String responseName = entry.getKey().toLowerCase( Locale.ROOT );
                if ( responseName.equalsIgnoreCase( attributeName ) )
                {
                    results.addAll( entry.getValue() );
                }
                else if ( responseName.startsWith( rangePrefix ) )
                {
                    results.addAll( entry.getValue() );
                    final String rangeEnd = responseName.substring( responseName.lastIndexOf( '-' ) + 1 );
                    if ( !RANGE_END.equals( rangeEnd ) )
                    {
                        nextStart = nextRangeStart( responseName, rangeEnd, nextStart );
                        requestName = attributeName + RANGE_OPTION + nextStart + "-" + RANGE_END;
                    }
                }
            }
        }
        return results;
    }

    private static int nextRangeStart( final String responseName, final String rangeEnd, final int currentStart )
            throws ChaiOperationException
    {
        try
        {
            final int nextStart = Integer.parseInt( rangeEnd ) + 1;
            if ( nextStart > currentStart )
            {
                return nextStart;
            }
        }
        catch ( NumberFormatException e )
        {
            throw new ChaiOperationException( "unexpected attribute range in response: " + responseName, ChaiError.UNKNOWN, e );
        }
        throw new ChaiOperationException( "unexpected attribute range in response: " + responseName, ChaiError.UNKNOWN );
    }
}
