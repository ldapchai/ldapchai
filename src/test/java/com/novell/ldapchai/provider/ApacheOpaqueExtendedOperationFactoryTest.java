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

import org.apache.directory.api.asn1.util.Asn1Buffer;
import org.apache.directory.api.ldap.codec.api.LdapApiService;
import org.apache.directory.api.ldap.codec.api.LdapApiServiceFactory;
import org.apache.directory.api.ldap.codec.api.LdapEncoder;
import org.apache.directory.api.ldap.model.message.OpaqueExtendedRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class ApacheOpaqueExtendedOperationFactoryTest
{
    private static final String PASSWORD_MODIFY_OID = "1.3.6.1.4.1.4203.1.11.1";

    @Test
    void requestValueIsEncoded()
            throws Exception
    {
        // an oid the api has its own factory for, and one that is unknown to it
        for ( final String oid : new String[] {PASSWORD_MODIFY_OID, "1.2.3"} )
        {
            final LdapApiService codec = ApacheOpaqueExtendedOperationFactory.newCodecService();
            ApacheOpaqueExtendedOperationFactory.register( codec, oid );

            final byte[] encoded = encode( codec, new OpaqueExtendedRequest( oid, new byte[] {0x30, 0x01, 0x05} ) );

            // ends with the requestValue element, context tag 1
            final String hex = toHex( encoded );
            Assertions.assertTrue( hex.endsWith( "8103300105" ), hex );
        }
    }

    @Test
    void requestWithoutValue()
            throws Exception
    {
        final LdapApiService codec = ApacheOpaqueExtendedOperationFactory.newCodecService();
        ApacheOpaqueExtendedOperationFactory.register( codec, "1.2.3" );

        // ends with the requestName element, context tag 0
        final String hex = toHex( encode( codec, new OpaqueExtendedRequest( "1.2.3" ) ) );
        Assertions.assertTrue( hex.endsWith( "8005312E322E33" ), hex );
    }

    @Test
    void defaultCodecIsNotModified()
            throws Exception
    {
        ApacheOpaqueExtendedOperationFactory.register( ApacheOpaqueExtendedOperationFactory.newCodecService(), PASSWORD_MODIFY_OID );
        Assertions.assertFalse( LdapApiServiceFactory.getSingleton().getExtendedRequestFactories().get( PASSWORD_MODIFY_OID )
                instanceof ApacheOpaqueExtendedOperationFactory );
    }

    private static byte[] encode( final LdapApiService codec, final OpaqueExtendedRequest request )
            throws Exception
    {
        request.setMessageId( 1 );
        return LdapEncoder.encodeMessage( new Asn1Buffer(), codec, request ).array();
    }

    private static String toHex( final byte[] bytes )
    {
        final StringBuilder hex = new StringBuilder();
        for ( final byte loopByte : bytes )
        {
            hex.append( String.format( "%02X", loopByte ) );
        }
        return hex.toString();
    }
}
