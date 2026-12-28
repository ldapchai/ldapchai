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

package com.novell.ldapchai.impl;

import com.novell.ldapchai.ChaiUser;
import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.exception.ChaiError;
import com.novell.ldapchai.exception.ChaiOperationException;
import com.novell.ldapchai.exception.ChaiPasswordPolicyException;
import com.novell.ldapchai.exception.ChaiUnavailableException;
import com.novell.ldapchai.provider.ChaiConfiguration;
import com.novell.ldapchai.provider.ChaiProviderFactory;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

class ChangePasswordTest
{
    private static final String USER_DN = "cn=user,o=org";
    private static final String OLD = "old-password";
    private static final String NEW = "new-password";

    private final List<String> writes = new ArrayList<>();

    @ParameterizedTest
    @EnumSource( value = DirectoryVendor.class, names = {"OPEN_LDAP", "LLDAP", "DIRECTORY_SERVER_389", "FREEIPA", "ORACLE_DS", "APACHE_DS", "GENERIC"} )
    void missingOldPasswordRejected( final DirectoryVendor vendor )
            throws Exception
    {
        final ChaiUser user = newUser( vendor, "ldap://localhost", null );
        for ( final String oldPassword : new String[] {null, ""} )
        {
            assertError( ChaiError.PASSWORD_BADOLDPASSWORD, user, oldPassword );
        }
        Assertions.assertEquals( Collections.emptyList(), writes );
    }

    @ParameterizedTest
    @EnumSource( value = DirectoryVendor.class, names = {"DIRECTORY_SERVER_389", "FREEIPA", "ORACLE_DS"} )
    void removeOldAndAddNew( final DirectoryVendor vendor )
            throws Exception
    {
        newUser( vendor, "ldap://localhost", null ).changePassword( OLD, NEW );
        Assertions.assertEquals( Collections.singletonList( "replace " + OLD + " " + NEW ), writes );

        for ( final String message : new String[] {"[LDAP: error code 16 - No Such Attribute]", "No Such Attribute", "NO_SUCH_ATTRIBUTE"} )
        {
            assertError( ChaiError.PASSWORD_BADOLDPASSWORD, newUser( vendor, "ldap://localhost", message ), OLD );
        }
        assertNotBadOldPassword( newUser( vendor, "ldap://localhost", "[LDAP: error code 19 - invalid password syntax]" ) );
    }

    @Test
    void oracleDsPolicyErrorKept()
            throws Exception
    {
        final ChaiUser user = newUser( DirectoryVendor.ORACLE_DS, "ldap://localhost", "[LDAP: error code 19 - password in history]" );
        Assertions.assertThrows( ChaiPasswordPolicyException.class, () -> user.changePassword( OLD, NEW ) );
    }

    @Test
    void openLdap()
            throws Exception
    {
        newUser( DirectoryVendor.OPEN_LDAP, "ldap://localhost", null ).changePassword( OLD, NEW );
        Assertions.assertEquals( Collections.singletonList( "extended" ), writes );

        assertError( ChaiError.PASSWORD_BADOLDPASSWORD,
                newUser( DirectoryVendor.OPEN_LDAP, "ldap://localhost", "[LDAP: error code 53 - unwilling to verify old password]" ), OLD );
        assertNotBadOldPassword( newUser( DirectoryVendor.OPEN_LDAP, "ldap://localhost", "[LDAP: error code 53 - other reason]" ) );
    }

    @Test
    void eDirectory()
            throws Exception
    {
        // the first is reported by nmas, the second by a modify
        assertError( ChaiError.PASSWORD_BADOLDPASSWORD, newUser( DirectoryVendor.EDIRECTORY, "ldap://localhost", "nmas error -669" ), OLD );
        assertError( ChaiError.PASSWORD_BADOLDPASSWORD,
                newUser( DirectoryVendor.EDIRECTORY, "ldap://localhost", "[LDAP: error code 49 - NDS error: failed authentication (-669)]" ), OLD );
        assertNotBadOldPassword( newUser( DirectoryVendor.EDIRECTORY, "ldap://localhost", "nmas error -216" ) );
    }

    @Test
    void activeDirectory()
            throws Exception
    {
        assertError( ChaiError.PASSWORD_BADOLDPASSWORD, newUser( DirectoryVendor.ACTIVE_DIRECTORY, "ldap://localhost",
                "[LDAP: error code 19 - 00000056: AtrErr: DSID-03191077, #1: 0: 00000056: DSID-03191077, problem 1005 (CONSTRAINT_ATT_TYPE)]" ), OLD );
        // new password does not meet the policy
        assertError( ChaiError.PASSWORD_BADPASSWORD, newUser( DirectoryVendor.ACTIVE_DIRECTORY, "ldap://localhost",
                "[LDAP: error code 19 - 0000052D: AtrErr: DSID-03191077, #1: 0: 0000052D: DSID-03191077, problem 1005 (CONSTRAINT_ATT_TYPE)]" ), OLD );
    }

    @ParameterizedTest
    @EnumSource( value = DirectoryVendor.class, names = {"LLDAP", "APACHE_DS", "GENERIC"} )
    void loginBeforeChange( final DirectoryVendor vendor )
            throws Exception
    {
        try ( BindServer server = new BindServer(); BindServer second = new BindServer() )
        {
            final ChaiUser user = newUser( vendor, server.url() + "," + second.url(), null );
            assertError( ChaiError.PASSWORD_BADOLDPASSWORD, user, "wrong" );
            Assertions.assertEquals( Collections.emptyList(), writes );
            // a rejected login is not repeated
            Assertions.assertEquals( 1, server.binds );
            Assertions.assertEquals( 0, second.binds );

            user.changePassword( OLD, NEW );
            Assertions.assertEquals( Collections.singletonList( vendor == DirectoryVendor.LLDAP ? "extended" : "write " + NEW ), writes );
            Assertions.assertEquals( 2, server.binds );
        }
    }

    @Test
    void loginUsesNextServer()
            throws Exception
    {
        final String closedUrl;
        try ( BindServer closed = new BindServer() )
        {
            closedUrl = closed.url();
        }

        try ( BindServer server = new BindServer() )
        {
            newUser( DirectoryVendor.GENERIC, closedUrl + "," + server.url(), null ).changePassword( OLD, NEW );
            Assertions.assertEquals( Collections.singletonList( "write " + NEW ), writes );
        }

        writes.clear();
        final ChaiUser user = newUser( DirectoryVendor.GENERIC, closedUrl, null );
        Assertions.assertThrows( ChaiUnavailableException.class, () -> user.changePassword( OLD, NEW ) );
        Assertions.assertEquals( Collections.emptyList(), writes );
    }

    private static void assertError( final ChaiError expected, final ChaiUser user, final String oldPassword )
    {
        final ChaiPasswordPolicyException e = Assertions.assertThrows( ChaiPasswordPolicyException.class, () -> user.changePassword( oldPassword, NEW ) );
        Assertions.assertEquals( expected, e.getErrorCode() );
    }

    private static void assertNotBadOldPassword( final ChaiUser user )
    {
        final ChaiOperationException e = Assertions.assertThrows( ChaiOperationException.class, () -> user.changePassword( OLD, NEW ) );
        Assertions.assertNotEquals( ChaiError.PASSWORD_BADOLDPASSWORD, e.getErrorCode() );
    }

    private ChaiUser newUser( final DirectoryVendor vendor, final String urls, final String error )
            throws Exception
    {
        final ChaiConfiguration chaiConfiguration = ChaiConfiguration.builder( urls, "cn=admin", "password" ).build();
        final ChaiProviderFactory providerFactory = ChaiProviderFactory.newProviderFactory();
        final Map<String, MockProvider.Handler> handlers = new HashMap<>();
        handlers.put( "getChaiConfiguration", args -> chaiConfiguration );
        handlers.put( "getProviderFactory", args -> providerFactory );
        handlers.put( "writeStringAttribute", args -> write( error, "write " + ( ( Set<?> ) args[2] ).iterator().next() ) );
        handlers.put( "replaceStringAttribute", args -> write( error, "replace " + args[2] + " " + args[3] ) );
        handlers.put( "replaceBinaryAttribute", args -> write( error, "replace" ) );
        handlers.put( "extendedOperation", args -> write( error, "extended" ) );
        return MockProvider.newProvider( vendor, handlers ).getEntryFactory().newChaiUser( USER_DN );
    }

    private Object write( final String error, final String description )
            throws ChaiOperationException
    {
        if ( error != null )
        {
            throw new ChaiOperationException( error, ChaiError.UNKNOWN );
        }
        writes.add( description );
        return null;
    }

    /**
     * Answers ldap bind requests, and accepts only the correct user and password.
     */
    private static class BindServer implements AutoCloseable
    {
        private final ServerSocket serverSocket = new ServerSocket( 0, 50, InetAddress.getByName( "127.0.0.1" ) );
        private volatile int binds;

        BindServer()
                throws IOException
        {
            final Thread thread = new Thread( this::run );
            thread.setDaemon( true );
            thread.start();
        }

        String url()
        {
            return "ldap://127.0.0.1:" + serverSocket.getLocalPort();
        }

        private void run()
        {
            while ( !serverSocket.isClosed() )
            {
                try ( Socket socket = serverSocket.accept() )
                {
                    final byte[] buffer = new byte[4096];
                    final InputStream inputStream = socket.getInputStream();
                    final int length = inputStream.read( buffer );
                    if ( length > 0 )
                    {
                        binds++;
                        final String request = new String( buffer, 0, length, StandardCharsets.ISO_8859_1 );
                        final boolean valid = request.contains( USER_DN ) && request.contains( OLD );
                        // LDAPMessage with message id 1 and a BindResponse
                        socket.getOutputStream().write( new byte[] {0x30, 0x0c, 0x02, 0x01, 0x01, 0x61, 0x07, 0x0a, 0x01, ( byte ) ( valid ? 0 : 49 ), 0x04, 0x00, 0x04, 0x00} );
                        // wait for the client to close
                        while ( inputStream.read( buffer ) >= 0 )
                        {
                            continue;
                        }
                    }
                }
                catch ( IOException e )
                {
                    // closed
                    continue;
                }
            }
        }

        @Override
        public void close()
                throws IOException
        {
            serverSocket.close();
        }
    }
}
