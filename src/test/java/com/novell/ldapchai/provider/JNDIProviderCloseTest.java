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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class JNDIProviderCloseTest
{
    private static final byte[] BIND_RESPONSE = {0x30, 0x0c, 0x02, 0x01, 0x01, 0x61, 0x07, 0x0a, 0x01, 0x00, 0x04, 0x00, 0x04, 0x00};

    /**
     * The server accepts the bind and never answers the search that follows, closing the provider must end the connection.
     */
    @Test
    @Timeout( 30 )
    public void closeEndsConnectionWithOperationInProgress()
            throws Exception
    {
        final CountDownLatch searchReceived = new CountDownLatch( 1 );
        final CountDownLatch connectionClosed = new CountDownLatch( 1 );

        try ( ServerSocket serverSocket = new ServerSocket( 0, 1, InetAddress.getByName( "127.0.0.1" ) ) )
        {
            startThread( () -> serve( serverSocket, searchReceived, connectionClosed ) );

            final ChaiConfiguration configuration = ChaiConfiguration.builder( "ldap://127.0.0.1:" + serverSocket.getLocalPort(), "cn=admin", "password" )
                    .setSetting( ChaiSetting.FAILOVER_ENABLE, "false" )
                    .setSetting( ChaiSetting.WATCHDOG_ENABLE, "false" )
                    .build();
            final ChaiProvider provider = ChaiProviderFactory.newProviderFactory().newProvider( configuration );
            final CountDownLatch operationEnded = new CountDownLatch( 1 );
            startThread( () ->
            {
                try
                {
                    provider.readStringAttribute( "cn=user", "cn" );
                }
                catch ( Exception e )
                {
                    operationEnded.countDown();
                }
            } );

            Assertions.assertTrue( searchReceived.await( 10, TimeUnit.SECONDS ) );
            provider.close();
            Assertions.assertTrue( connectionClosed.await( 5, TimeUnit.SECONDS ) );
            Assertions.assertTrue( operationEnded.await( 5, TimeUnit.SECONDS ) );
        }
    }

    private static void startThread( final Runnable runnable )
    {
        final Thread thread = new Thread( runnable );
        thread.setDaemon( true );
        thread.start();
    }

    private static void serve( final ServerSocket serverSocket, final CountDownLatch searchReceived, final CountDownLatch connectionClosed )
    {
        try ( Socket socket = serverSocket.accept() )
        {
            final InputStream inputStream = socket.getInputStream();
            final byte[] buffer = new byte[4096];
            if ( inputStream.read( buffer ) > 0 )
            {
                socket.getOutputStream().write( BIND_RESPONSE );
            }
            while ( inputStream.read( buffer ) > 0 )
            {
                searchReceived.countDown();
            }
            connectionClosed.countDown();
        }
        catch ( IOException e )
        {
            connectionClosed.countDown();
        }
    }
}
