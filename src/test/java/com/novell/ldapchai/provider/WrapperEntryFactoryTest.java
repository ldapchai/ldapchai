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

import java.lang.reflect.Proxy;

public class WrapperEntryFactoryTest
{
    // the interface is repeated because the wrappers only use the interfaces of the class itself
    private static class TestProvider extends JNDIProviderImpl implements ChaiProviderImplementor
    {
        private final ChaiProviderFactory testProviderFactory = ChaiProviderFactory.newProviderFactory();

        @Override
        public ChaiProviderFactory getProviderFactory()
        {
            return testProviderFactory;
        }
    }

    private static ChaiProviderImplementor newProvider( final ChaiSetting setting )
    {
        final ChaiConfiguration configuration = ChaiConfiguration.builder( "ldap://localhost", "cn=admin", "password" )
                .setSetting( setting, "true" )
                .setSetting( ChaiSetting.DEFAULT_VENDOR, DirectoryVendor.GENERIC.name() )
                .build();
        final TestProvider provider = new TestProvider();
        provider.chaiConfig = configuration;
        return provider;
    }

    @Test
    public void readOnlyAppliesToEntries()
            throws Exception
    {
        final ChaiProvider provider = ReadOnlyWrapper.forProvider( newProvider( ChaiSetting.READONLY ) );
        Assertions.assertSame( provider, provider.getEntryFactory().getChaiProvider() );
        Assertions.assertThrows( ChaiOperationException.class,
                () -> provider.getEntryFactory().newChaiEntry( "cn=test" ).writeStringAttribute( "description", "test" ) );
    }

    @Test
    public void otherWrappersApplyToEntries()
    {
        final ChaiProvider threadSafe = ThreadSafeWrapper.forProvider( newProvider( ChaiSetting.THREAD_SAFE_ENABLE ) );
        Assertions.assertSame( threadSafe, threadSafe.getEntryFactory().getChaiProvider() );

        final ChaiProvider wireTrace = WireTraceWrapper.forProvider( newProvider( ChaiSetting.WIRETRACE_ENABLE ) );
        Assertions.assertSame( wireTrace, wireTrace.getEntryFactory().getChaiProvider() );

        Assertions.assertTrue( Proxy.isProxyClass( threadSafe.getClass() ) );
    }
}
