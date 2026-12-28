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
import org.apache.directory.api.ldap.codec.api.AbstractExtendedOperationFactory;
import org.apache.directory.api.ldap.codec.api.LdapApiService;
import org.apache.directory.api.ldap.codec.standalone.StandaloneLdapApiService;
import org.apache.directory.api.ldap.model.message.ExtendedRequest;
import org.apache.directory.api.ldap.model.message.ExtendedResponse;
import org.apache.directory.api.ldap.model.message.OpaqueExtendedRequest;
import org.apache.directory.api.ldap.model.message.OpaqueExtendedResponse;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Passes extended operation values through the Apache LDAP API without interpreting them.  The API only sends the value of
 * an extended request if a factory is registered for the request's OID, otherwise the value is silently omitted.
 */
final class ApacheOpaqueExtendedOperationFactory extends AbstractExtendedOperationFactory
{
    private ApacheOpaqueExtendedOperationFactory( final LdapApiService codec, final String oid )
    {
        super( codec, oid );
    }

    /**
     * Create a codec service that is independent of the JVM wide default instance, so that it can be passed
     * to {@link #register(LdapApiService, String)}.
     */
    static LdapApiService newCodecService()
            throws Exception
    {
        final StandaloneLdapApiService codec = new StandaloneLdapApiService();

        // factories are registered while the connection's I/O threads may be reading them
        codec.setExtendedRequestFactories( new ConcurrentHashMap<>( codec.getExtendedRequestFactories() ) );
        codec.setExtendedResponseFactories( new ConcurrentHashMap<>( codec.getExtendedResponseFactories() ) );
        return codec;
    }

    static void register( final LdapApiService codec, final String oid )
    {
        if ( !( codec.getExtendedRequestFactories().get( oid ) instanceof ApacheOpaqueExtendedOperationFactory ) )
        {
            final ApacheOpaqueExtendedOperationFactory factory = new ApacheOpaqueExtendedOperationFactory( codec, oid );
            codec.registerExtendedResponse( factory );
            codec.registerExtendedRequest( factory );
        }
    }

    @Override
    public ExtendedRequest newRequest()
    {
        return new OpaqueExtendedRequest( oid );
    }

    @Override
    public ExtendedRequest newRequest( final byte[] value )
    {
        return new OpaqueExtendedRequest( oid, value );
    }

    @Override
    public ExtendedResponse newResponse()
    {
        return new OpaqueExtendedResponse( oid );
    }

    @Override
    public ExtendedResponse newResponse( final byte[] value )
    {
        final OpaqueExtendedResponse response = new OpaqueExtendedResponse( oid );
        response.setResponseValue( value );
        return response;
    }

    @Override
    public void encodeValue( final Asn1Buffer buffer, final ExtendedRequest extendedRequest )
    {
        final byte[] value = ( ( OpaqueExtendedRequest ) extendedRequest ).getRequestValue();
        if ( value != null )
        {
            buffer.put( value );
        }
    }

    @Override
    public void decodeValue( final ExtendedResponse extendedResponse, final byte[] responseValue )
    {
        ( ( OpaqueExtendedResponse ) extendedResponse ).setResponseValue( responseValue );
    }
}
