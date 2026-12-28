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
import org.bouncycastle.asn1.ASN1Encodable;
import org.bouncycastle.asn1.ASN1Enumerated;
import org.bouncycastle.asn1.ASN1InputStream;
import org.bouncycastle.asn1.ASN1Integer;
import org.bouncycastle.asn1.ASN1OctetString;
import org.bouncycastle.asn1.ASN1Primitive;
import org.bouncycastle.asn1.ASN1Sequence;
import org.bouncycastle.asn1.ASN1TaggedObject;
import org.bouncycastle.asn1.BERTags;
import org.bouncycastle.asn1.DEROctetString;
import org.bouncycastle.asn1.DERSequence;
import org.bouncycastle.asn1.DERSet;
import org.bouncycastle.asn1.DERTaggedObject;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Uses a minimal ldap server that returns two entries and a referral for every search, like an Active Directory domain root.
 */
class JNDIReferralTest
{
    private static final int BIND_REQUEST = 0;
    private static final int BIND_RESPONSE = 1;
    private static final int SEARCH_REQUEST = 3;
    private static final int SEARCH_ENTRY = 4;
    private static final int SEARCH_DONE = 5;
    private static final int SEARCH_REFERENCE = 19;

    @Test
    void entriesAreReturnedWhenReferralsAreNotFollowed()
            throws Exception
    {
        Assertions.assertEquals( 2, search( false ) );
    }

    @Test
    void unreachableReferralIsReportedWhenFollowed()
    {
        Assertions.assertThrows( ChaiOperationException.class, () -> search( true ) );
    }

    private static int search( final boolean followReferrals )
            throws Exception
    {
        try ( ServerSocket serverSocket = new ServerSocket( 0, 10, InetAddress.getByName( "127.0.0.1" ) ) )
        {
            final Thread server = new Thread( () -> acceptConnections( serverSocket ) );
            server.setDaemon( true );
            server.start();

            final ChaiConfiguration configuration = ChaiConfiguration
                    .builder( "ldap://127.0.0.1:" + serverSocket.getLocalPort(), "cn=admin", "password" )
                    .setSetting( ChaiSetting.FAILOVER_ENABLE, "false" )
                    .setSetting( ChaiSetting.WATCHDOG_ENABLE, "false" )
                    .setSetting( ChaiSetting.LDAP_FOLLOW_REFERRALS, String.valueOf( followReferrals ) )
                    .build();
            final ChaiProvider provider = ChaiProviderFactory.newProviderFactory().newProvider( configuration );
            try
            {
                return provider.search( "o=org", new SearchHelper() ).size();
            }
            finally
            {
                provider.close();
            }
        }
    }

    private static void acceptConnections( final ServerSocket serverSocket )
    {
        while ( !serverSocket.isClosed() )
        {
            try ( Socket socket = serverSocket.accept() )
            {
                serve( socket );
            }
            catch ( IOException e )
            {
                // connection or server closed
            }
        }
    }

    private static void serve( final Socket socket )
            throws IOException
    {
        final ASN1InputStream input = new ASN1InputStream( socket.getInputStream() );
        final OutputStream output = socket.getOutputStream();
        ASN1Primitive message = input.readObject();
        while ( message != null )
        {
            final ASN1Integer id = ( ASN1Integer ) ( ( ASN1Sequence ) message ).getObjectAt( 0 );
            final ASN1TaggedObject request = ( ASN1TaggedObject ) ( ( ASN1Sequence ) message ).getObjectAt( 1 );
            if ( request.getTagNo() == BIND_REQUEST )
            {
                send( output, id, BIND_RESPONSE, success() );
            }
            else if ( request.getTagNo() == SEARCH_REQUEST )
            {
                final ASN1Sequence search = ( ASN1Sequence ) request.getBaseUniversal( false, BERTags.SEQUENCE );
                final String baseDN = new String( ( ( ASN1OctetString ) search.getObjectAt( 0 ) ).getOctets(), StandardCharsets.UTF_8 );
                if ( baseDN.isEmpty() )
                {
                    send( output, id, SEARCH_ENTRY, entry( "" ) );
                }
                else
                {
                    send( output, id, SEARCH_ENTRY, entry( "cn=user1," + baseDN ) );
                    send( output, id, SEARCH_ENTRY, entry( "cn=user2," + baseDN ) );
                    send( output, id, SEARCH_REFERENCE, new DERSequence( string( "ldap://127.0.0.1:1/ou=other," + baseDN ) ) );
                }
                send( output, id, SEARCH_DONE, success() );
            }
            message = input.readObject();
        }
    }

    private static DERSequence success()
    {
        return new DERSequence( new ASN1Encodable[] {new ASN1Enumerated( 0 ), string( "" ), string( "" )} );
    }

    private static DERSequence entry( final String dn )
    {
        final DERSequence attribute = new DERSequence( new ASN1Encodable[] {string( "objectClass" ), new DERSet( string( "top" ) )} );
        return new DERSequence( new ASN1Encodable[] {string( dn ), new DERSequence( attribute )} );
    }

    private static DEROctetString string( final String value )
    {
        return new DEROctetString( value.getBytes( StandardCharsets.UTF_8 ) );
    }

    private static void send( final OutputStream output, final ASN1Integer id, final int type, final DERSequence response )
            throws IOException
    {
        output.write( new DERSequence( new ASN1Encodable[] {id, new DERTaggedObject( false, BERTags.APPLICATION, type, response )} ).getEncoded() );
        output.flush();
    }
}
