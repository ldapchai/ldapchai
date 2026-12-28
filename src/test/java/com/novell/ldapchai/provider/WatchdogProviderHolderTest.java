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

import java.lang.reflect.Proxy;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class WatchdogProviderHolderTest
{
    /**
     * No request to the server is answered, the watchdog must still close the connection.
     */
    @Test
    @Timeout( 30 )
    public void operationTimeoutClosesConnection()
            throws Exception
    {
        final ChaiConfiguration configuration = ChaiConfiguration.builder( "ldap://localhost", "cn=admin", "password" )
                .setSetting( ChaiSetting.WATCHDOG_OPERATION_TIMEOUT, "1" )
                .build();
        final CountDownLatch operationStarted = new CountDownLatch( 1 );
        final CountDownLatch closed = new CountDownLatch( 1 );
        final ChaiProviderImplementor provider = ( ChaiProviderImplementor ) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ChaiProviderImplementor.class},
                ( proxy, method, args ) ->
                {
                    switch ( method.getName() )
                    {
                        case "getChaiConfiguration":
                            return configuration;

                        case "isConnected":
                            return true;

                        case "getProviderFactory":
                            return null;

                        case "close":
                            closed.countDown();
                            return null;

                        default:
                            operationStarted.countDown();
                            closed.await();
                            return null;
                    }
                } );

        final WatchdogProviderHolder holder = new WatchdogProviderHolder( "test", provider, WatchdogWrapper.Settings.fromConfig( configuration ) );
        startThread( () -> holder.execute( chaiProvider -> chaiProvider.readStringAttribute( "cn=user", "cn" ) ) );
        Assertions.assertTrue( operationStarted.await( 5, TimeUnit.SECONDS ) );
        Thread.sleep( 100 );

        startThread( () ->
        {
            holder.periodicStatusCheck();
            return null;
        } );
        Assertions.assertTrue( closed.await( 5, TimeUnit.SECONDS ) );
    }

    private static void startThread( final Callable<?> callable )
    {
        final Thread thread = new Thread( () ->
        {
            try
            {
                callable.call();
            }
            catch ( Exception e )
            {
                throw new IllegalStateException( e );
            }
        } );
        thread.setDaemon( true );
        thread.start();
    }
}
