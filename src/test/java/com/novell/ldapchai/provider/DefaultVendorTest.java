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

public class DefaultVendorTest
{
    private static DirectoryVendor readVendor( final ChaiProviderFactory factory, final DirectoryVendor configuredVendor )
            throws Exception
    {
        final ChaiConfiguration configuration = ChaiConfiguration.builder( "ldap://localhost", "cn=admin", "password" )
                .setSetting( ChaiSetting.DEFAULT_VENDOR, configuredVendor.name() )
                .build();
        final JNDIProviderImpl provider = new JNDIProviderImpl()
        {
            @Override
            public ChaiProviderFactory getProviderFactory()
            {
                return factory;
            }
        };
        provider.chaiConfig = configuration;
        return provider.getDirectoryVendor();
    }

    @Test
    public void configuredVendorIsNotOverriddenByCache()
            throws Exception
    {
        final ChaiProviderFactory factory = ChaiProviderFactory.newProviderFactory();
        factory.getCentralService().addVendorCache( ChaiConfiguration.builder( "ldap://localhost", "cn=admin", "password" ).build(), DirectoryVendor.EDIRECTORY );
        Assertions.assertEquals( DirectoryVendor.OPEN_LDAP, readVendor( factory, DirectoryVendor.OPEN_LDAP ) );
        Assertions.assertEquals( DirectoryVendor.ACTIVE_DIRECTORY, readVendor( factory, DirectoryVendor.ACTIVE_DIRECTORY ) );
    }
}
