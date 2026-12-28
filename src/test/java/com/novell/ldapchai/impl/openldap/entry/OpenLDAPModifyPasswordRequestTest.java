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

package com.novell.ldapchai.impl.openldap.entry;

import com.novell.ldapchai.provider.ChaiConfiguration;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import javax.naming.SizeLimitExceededException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

class OpenLDAPModifyPasswordRequestTest
{
    private static final ChaiConfiguration CONFIG = ChaiConfiguration.builder( "ldap://localhost", "", "" ).build();

    @ParameterizedTest
    @CsvSource( {
            // content length 127 and 128, the boundary between short and long form lengths
            "66, 57, 307F",
            "66, 58, 308180",
            // password and dn lengths across their own boundary
            "10, 127, 30818D",
            "10, 128, 30818F",
            "128, 10, 30818F",
            // content length 255 and 256
            "125, 125, 3081FE",
            "125, 126, 3081FF",
            "125, 127, 30820100",
            "300, 300, 30820260",
            "600, 600, 308204B8",
    } )
    void encodedLengths( final int dnLength, final int passwordLength, final String expectedHeader )
            throws Exception
    {
        final String dn = repeat( "d", dnLength );
        final String password = repeat( "p", passwordLength );
        final byte[] encoded = new OpenLDAPModifyPasswordRequest( dn, password, CONFIG ).getEncodedValue();

        final StringBuilder header = new StringBuilder();
        for ( int i = 0; i < expectedHeader.length() / 2; i++ )
        {
            header.append( String.format( "%02X", encoded[i] ) );
        }
        Assertions.assertEquals( expectedHeader, header.toString() );
        assertDecodes( dn, password, encoded );
    }

    @Test
    void multiByteCharacters()
            throws Exception
    {
        // 60 characters, but 120 and 180 bytes
        final String dn = "cn=" + repeat( String.valueOf( (char) 0xe9 ), 60 );
        final String password = repeat( String.valueOf( (char) 0x20ac ), 60 );
        assertDecodes( dn, password, new OpenLDAPModifyPasswordRequest( dn, password, CONFIG ).getEncodedValue() );
    }

    @Test
    void emptyValuesRejected()
    {
        Assertions.assertThrows( SizeLimitExceededException.class, () -> new OpenLDAPModifyPasswordRequest( "", "password", CONFIG ) );
        Assertions.assertThrows( SizeLimitExceededException.class, () -> new OpenLDAPModifyPasswordRequest( "cn=user", "", CONFIG ) );
    }

    @Test
    void oldPasswordIncluded()
            throws Exception
    {
        final byte[] encoded = new OpenLDAPModifyPasswordRequest( "cn=user", "old", "new", CONFIG ).getEncodedValue();
        final ByteBuffer sequence = ByteBuffer.wrap( readElement( ByteBuffer.wrap( encoded ), 0x30 ) );
        Assertions.assertEquals( "cn=user", new String( readElement( sequence, 0x80 ), StandardCharsets.UTF_8 ) );
        Assertions.assertEquals( "old", new String( readElement( sequence, 0x81 ), StandardCharsets.UTF_8 ) );
        Assertions.assertEquals( "new", new String( readElement( sequence, 0x82 ), StandardCharsets.UTF_8 ) );
        Assertions.assertFalse( sequence.hasRemaining() );

        Assertions.assertThrows( SizeLimitExceededException.class, () -> new OpenLDAPModifyPasswordRequest( "cn=user", "", "new", CONFIG ) );
        Assertions.assertThrows( NullPointerException.class, () -> new OpenLDAPModifyPasswordRequest( "cn=user", null, "new", CONFIG ) );
    }

    private static void assertDecodes( final String dn, final String password, final byte[] encoded )
    {
        final ByteBuffer outer = ByteBuffer.wrap( encoded );
        final ByteBuffer sequence = ByteBuffer.wrap( readElement( outer, 0x30 ) );
        Assertions.assertFalse( outer.hasRemaining() );
        Assertions.assertEquals( dn, new String( readElement( sequence, 0x80 ), StandardCharsets.UTF_8 ) );
        Assertions.assertEquals( password, new String( readElement( sequence, 0x82 ), StandardCharsets.UTF_8 ) );
        Assertions.assertFalse( sequence.hasRemaining() );
    }

    private static byte[] readElement( final ByteBuffer buffer, final int expectedTag )
    {
        Assertions.assertEquals( expectedTag, buffer.get() & 0xff );
        int length = buffer.get() & 0xff;
        if ( length > 0x7f )
        {
            int lengthBytes = length & 0x7f;
            length = 0;
            while ( lengthBytes-- > 0 )
            {
                length = length << 8 | buffer.get() & 0xff;
            }
        }
        final byte[] value = new byte[length];
        buffer.get( value );
        return value;
    }

    private static String repeat( final String value, final int count )
    {
        final String[] values = new String[count];
        Arrays.fill( values, value );
        return String.join( "", values );
    }
}
