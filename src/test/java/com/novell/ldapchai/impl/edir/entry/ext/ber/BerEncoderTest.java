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

package com.novell.ldapchai.impl.edir.entry.ext.ber;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;

class BerEncoderTest
{
    /** Sizes on either side of the default 1024 byte buffer, and beyond its first expansion. */
    @ParameterizedTest
    @ValueSource( ints = {10, 1000, 1024, 5000, 100_000} )
    void bufferExpands( final int size )
            throws Exception
    {
        final byte[] value = new byte[size];
        Arrays.fill( value, (byte) 7 );

        final BerEncoder encoder = new BerEncoder();
        encoder.beginSeq( Ber.ASN_SEQUENCE | Ber.ASN_CONSTRUCTOR );
        encoder.encodeInt( 42 );
        encoder.encodeOctetString( value, Ber.ASN_OCTET_STR );
        encoder.endSeq();

        final byte[] encoded = encoder.getTrimmedBuf();
        final BerDecoder decoder = new BerDecoder( encoded, 0, encoded.length );
        decoder.parseSeq( null );
        Assertions.assertEquals( 42, decoder.parseInt() );
        Assertions.assertArrayEquals( value, decoder.parseOctetString( Ber.ASN_OCTET_STR, null ) );
        Assertions.assertEquals( 0, decoder.bytesLeft() );
    }

    @ParameterizedTest
    @CsvSource( {
            "0, 020100",
            "127, 02017F",
            "128, 02020080",
            "284, 0202011C",
            "32768, 0203008000",
            "8388608, 020400800000",
            "2147483647, 02047FFFFFFF",
            "-1, 0201FF",
            "-129, 0202FF7F",
            "-2147483648, 020480000000",
    } )
    void encodeInt( final int value, final String expected )
            throws Exception
    {
        final BerEncoder encoder = new BerEncoder();
        encoder.encodeInt( value );

        final byte[] encoded = encoder.getTrimmedBuf();
        final StringBuilder hex = new StringBuilder();
        for ( final byte loopByte : encoded )
        {
            hex.append( String.format( "%02X", loopByte ) );
        }
        Assertions.assertEquals( expected, hex.toString() );
        if ( value >= 0 )
        {
            Assertions.assertEquals( value, new BerDecoder( encoded, 0, encoded.length ).parseInt() );
        }
    }
}
