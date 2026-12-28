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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;

public class CachingWrapperTest
{
    private final AtomicInteger readCount = new AtomicInteger();

    private ChaiProvider newProvider()
    {
        final ChaiConfiguration configuration = ChaiConfiguration.builder( "ldap://localhost", "cn=admin", "password" )
                .setSetting( ChaiSetting.CACHE_ENABLE, "true" )
                .setSetting( ChaiSetting.CACHE_MAXIMUM_AGE, "60000" )
                .setSetting( ChaiSetting.CACHE_MAXIMUM_SIZE, "1" )
                .build();
        final ChaiProviderImplementor provider = ( ChaiProviderImplementor ) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {ChaiProviderImplementor.class},
                ( proxy, method, args ) ->
                {
                    switch ( method.getName() )
                    {
                        case "getChaiConfiguration":
                            return configuration;

                        case "readStringAttribute":
                            if ( "missing".equals( args[1] ) )
                            {
                                throw new ChaiOperationException( "missing", ChaiError.NO_SUCH_ATTRIBUTE );
                            }
                            return "value" + readCount.incrementAndGet();

                        case "writeStringAttribute":
                            return null;

                        default:
                            throw new UnsupportedOperationException( method.getName() );
                    }
                } );
        return CachingWrapper.forProvider( provider );
    }

    @Test
    public void readsAreCachedUntilWrite()
            throws Exception
    {
        final ChaiProvider provider = newProvider();
        Assertions.assertEquals( "value1", provider.readStringAttribute( "cn=user", "a" ) );
        Assertions.assertEquals( "value1", provider.readStringAttribute( "cn=user", "a" ) );
        Assertions.assertEquals( "value2", provider.readStringAttribute( "cn=user", "b" ) );

        provider.writeStringAttribute( "cn=user", "a", Collections.singleton( "new" ), true );
        Assertions.assertEquals( "value3", provider.readStringAttribute( "cn=user", "a" ) );
        Assertions.assertEquals( "value4", provider.readStringAttribute( "cn=user", "b" ) );
    }

    @Test
    public void exceptionsAreNotWrapped()
    {
        Assertions.assertThrows( ChaiOperationException.class, () -> newProvider().readStringAttribute( "cn=user", "missing" ) );
    }
}
