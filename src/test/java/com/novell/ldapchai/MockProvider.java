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

package com.novell.ldapchai;

import com.novell.ldapchai.provider.ChaiConfiguration;
import com.novell.ldapchai.provider.ChaiProvider;
import com.novell.ldapchai.provider.DirectoryVendor;

import java.lang.reflect.Proxy;
import java.util.Map;

/**
 * Creates a {@link ChaiProvider} for unit tests that need no directory connection.
 */
public final class MockProvider
{
    private MockProvider()
    {
    }

    /**
     * Handles a provider method call.
     */
    public interface Handler
    {
        Object invoke( Object[] args ) throws Throwable;
    }

    public static ChaiProvider newProvider( final DirectoryVendor vendor, final Map<String, Handler> handlers )
    {
        final ChaiConfiguration chaiConfiguration = ChaiConfiguration.builder( "ldap://localhost", "cn=admin", "password" ).build();
        return ( ChaiProvider ) Proxy.newProxyInstance(
                MockProvider.class.getClassLoader(),
                new Class<?>[] {ChaiProvider.class},
                ( proxy, method, args ) ->
                {
                    final Handler handler = handlers.get( method.getName() );
                    if ( handler != null )
                    {
                        return handler.invoke( args );
                    }

                    switch ( method.getName() )
                    {
                        case "getDirectoryVendor":
                            return vendor;

                        case "getChaiConfiguration":
                            return chaiConfiguration;

                        case "getEntryFactory":
                            return ChaiEntryFactory.newChaiFactory( ( ChaiProvider ) proxy );

                        case "hashCode":
                            return System.identityHashCode( proxy );

                        case "equals":
                            return proxy == args[0];

                        case "toString":
                            return "MockProvider";

                        default:
                            throw new UnsupportedOperationException( method.getName() );
                    }
                } );
    }
}
