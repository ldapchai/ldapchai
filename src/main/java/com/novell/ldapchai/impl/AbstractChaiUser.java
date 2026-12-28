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

import com.novell.ldapchai.ChaiConstant;
import com.novell.ldapchai.ChaiGroup;
import com.novell.ldapchai.ChaiPasswordPolicy;
import com.novell.ldapchai.ChaiUser;
import com.novell.ldapchai.exception.ChaiError;
import com.novell.ldapchai.exception.ChaiErrors;
import com.novell.ldapchai.exception.ChaiException;
import com.novell.ldapchai.exception.ChaiOperationException;
import com.novell.ldapchai.exception.ChaiPasswordPolicyException;
import com.novell.ldapchai.exception.ChaiUnavailableException;
import com.novell.ldapchai.provider.ChaiConfiguration;
import com.novell.ldapchai.provider.ChaiProvider;
import com.novell.ldapchai.provider.ChaiSetting;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * A complete implementation of {@code ChaiUser} interface.
 * Clients looking to obtain a {@code ChaiUser} instance should look to {@link com.novell.ldapchai.ChaiEntryFactory}.
 *
 * @author Jason D. Rivard
 */

public abstract class AbstractChaiUser extends AbstractChaiEntry implements ChaiUser
{
    /**
     * This constructor is used to instantiate an ChaiUserImpl instance representing an inetOrgPerson user object in ldap.
     *
     * @param userDN       The DN of the user
     * @param chaiProvider Helper to connect to LDAP.
     */
    public AbstractChaiUser( final String userDN, final ChaiProvider chaiProvider )
    {
        super( userDN, chaiProvider );
    }

    @Override
    public final ChaiUser getAssistant()
            throws ChaiOperationException, ChaiUnavailableException
    {
        final String mgrDN = this.readStringAttribute( ATTR_MANAGER );
        if ( mgrDN == null )
        {
            return null;
        }
        return getChaiProvider().getEntryFactory().newChaiUser( mgrDN );
    }

    @Override
    public final Set<ChaiUser> getDirectReports()
            throws ChaiOperationException, ChaiUnavailableException
    {
        final Set<String> reportDNs = this.readMultiStringAttribute( ATTR_MANAGER );
        final Set<ChaiUser> reports = new LinkedHashSet<>( reportDNs.size() );
        for ( final String reporteeDN : reportDNs )
        {
            reports.add( getChaiProvider().getEntryFactory().newChaiUser( reporteeDN ) );
        }
        return Collections.unmodifiableSet( reports );
    }

    @Override
    public Set<ChaiGroup> getGroups()
            throws ChaiOperationException, ChaiUnavailableException
    {
        final Set<ChaiGroup> returnGroups = new LinkedHashSet<>();
        final Set<String> groups = this.readMultiStringAttribute( ChaiConstant.ATTR_LDAP_GROUP_MEMBERSHIP );
        for ( final String group : groups )
        {
            returnGroups.add( getChaiProvider().getEntryFactory().newChaiGroup( group ) );
        }
        return Collections.unmodifiableSet( returnGroups );
    }

    @Override
    public final ChaiUser getManager()
            throws ChaiOperationException, ChaiUnavailableException
    {
        final String mgrDN = this.readStringAttribute( ATTR_MANAGER );
        if ( mgrDN == null )
        {
            return null;
        }
        return getChaiProvider().getEntryFactory().newChaiUser( mgrDN );
    }


    @Override
    public boolean testPassword( final String password )
            throws ChaiUnavailableException, ChaiPasswordPolicyException
    {
        try
        {
            return this.compareStringAttribute( ATTR_PASSWORD, password );
        }
        catch ( ChaiOperationException e )
        {
            throw new ChaiPasswordPolicyException( e.getMessage(), ChaiErrors.getErrorForMessage( e.getMessage() ) );
        }
    }

    @Override
    public final String readSurname()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return this.readStringAttribute( ATTR_SURNAME );
    }

    @Override
    public String readUsername()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return this.readStringAttribute( ATTR_COMMON_NAME );
    }

    @Override
    public void addGroupMembership( final ChaiGroup theGroup )
            throws ChaiOperationException, ChaiUnavailableException
    {
        this.addAttribute( ChaiConstant.ATTR_LDAP_GROUP_MEMBERSHIP, theGroup.getEntryDN() );
        theGroup.addAttribute( ChaiConstant.ATTR_LDAP_MEMBER, this.getEntryDN() );
    }

    @Override
    public void removeGroupMembership( final ChaiGroup theGroup )
            throws ChaiOperationException, ChaiUnavailableException
    {
        this.deleteAttribute( ChaiConstant.ATTR_LDAP_GROUP_MEMBERSHIP, theGroup.getEntryDN() );
        theGroup.deleteAttribute( ChaiConstant.ATTR_LDAP_MEMBER, this.getEntryDN() );
    }

    @Override
    public String readGivenName()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return this.readStringAttribute( ATTR_GIVEN_NAME );
    }

    @Override
    public void setPassword( final String newPassword )
            throws ChaiUnavailableException, ChaiPasswordPolicyException, ChaiOperationException
    {
        this.setPassword( newPassword, false );
    }

    @Override
    public void setPassword( final String newPassword, final boolean enforcePasswordPolicy )
            throws ChaiUnavailableException, ChaiPasswordPolicyException, ChaiOperationException
    {
        try
        {
            writeStringAttribute( ATTR_PASSWORD, newPassword );
        }
        catch ( ChaiOperationException e )
        {
            throw ChaiPasswordPolicyException.forErrorMessage( e.getMessage(), e );
        }
    }

    @Override
    public void changePassword( final String oldPassword, final String newPassword )
            throws ChaiUnavailableException, ChaiPasswordPolicyException, ChaiOperationException
    {
        try
        {
            writeStringAttribute( ATTR_PASSWORD, newPassword );
        }
        catch ( ChaiOperationException e )
        {
            throw ChaiPasswordPolicyException.forErrorMessage( e.getMessage(), e );
        }
    }

    /**
     * Rejects a missing old password.  Many directories treat a login with an empty password as a successful anonymous login,
     * so an empty value must never be sent to the directory for verification.
     *
     * @param oldPassword old password value
     * @throws ChaiPasswordPolicyException if the value is null or empty
     */
    protected static void requireOldPassword( final String oldPassword )
            throws ChaiPasswordPolicyException
    {
        if ( oldPassword == null || oldPassword.isEmpty() )
        {
            throw new ChaiPasswordPolicyException( "old password is required", ChaiError.PASSWORD_BADOLDPASSWORD );
        }
    }

    /**
     * Verifies the old password by logging in as this user on a separate connection, which is closed immediately.  For use with
     * directories that can not verify the old password as part of the password change.
     *
     * @param oldPassword old password value
     * @throws ChaiPasswordPolicyException if the old password is not correct
     * @throws ChaiUnavailableException    if the login could not be attempted, or failed for some other reason
     */
    protected final void verifyOldPasswordByLogin( final String oldPassword )
            throws ChaiPasswordPolicyException, ChaiUnavailableException
    {
        requireOldPassword( oldPassword );

        final ChaiConfiguration chaiConfiguration = getChaiProvider().getChaiConfiguration();
        ChaiUnavailableException connectError = null;

        // fail-over is handled here because the fail-over provider can repeat a rejected login, which may lock the account.
        for ( final String url : chaiConfiguration.bindURLsAsList() )
        {
            final ChaiConfiguration loginConfiguration = ChaiConfiguration.builder( chaiConfiguration )
                    .setSetting( ChaiSetting.BIND_URLS, url )
                    .setSetting( ChaiSetting.FAILOVER_ENABLE, Boolean.FALSE.toString() )
                    .setSetting( ChaiSetting.BIND_DN, getEntryDN() )
                    .setSetting( ChaiSetting.BIND_PASSWORD, oldPassword )
                    .build();
            try
            {
                getChaiProvider().getProviderFactory().newProvider( loginConfiguration ).close();
                return;
            }
            catch ( ChaiUnavailableException e )
            {
                if ( isLdapResult( e, 49, "invalidCredentials" ) )
                {
                    throw new ChaiPasswordPolicyException( e.getMessage(), errorForRejectedLogin( e ) );
                }
                if ( !isCommunicationError( e ) )
                {
                    throw e;
                }
                connectError = e;
            }
        }

        throw connectError == null
                ? new ChaiUnavailableException( "no ldap url configured", ChaiError.COMMUNICATION )
                : connectError;
    }

    /**
     * Changes the password by removing the old value and adding the new value in one operation.  For use with directories that
     * reject the operation if the old value is not correct.
     *
     * @param oldPassword old password value
     * @param newPassword new password value
     * @throws ChaiOperationException   if the old password is not correct, or the new password is rejected
     * @throws ChaiUnavailableException if the directory server(s) are unavailable
     */
    protected final void replaceOldPassword( final String oldPassword, final String newPassword )
            throws ChaiOperationException, ChaiUnavailableException
    {
        requireOldPassword( oldPassword );

        try
        {
            replaceAttribute( ATTR_PASSWORD, oldPassword, newPassword );
        }
        catch ( ChaiOperationException e )
        {
            // the server reports that the value to be removed does not exist
            if ( isLdapResult( e, 16, "noSuchAttribute" ) )
            {
                throw new ChaiPasswordPolicyException( e.getMessage(), ChaiError.PASSWORD_BADOLDPASSWORD );
            }
            throw ChaiPasswordPolicyException.forErrorMessage( e.getMessage(), e );
        }
    }

    private static boolean isCommunicationError( final ChaiException e )
    {
        // the provider factory wraps the original error, and does not always keep its error code
        for ( Throwable t = e; t != null; t = t.getCause() )
        {
            if ( t instanceof ChaiException && ( ( ChaiException ) t ).getErrorCode() == ChaiError.COMMUNICATION )
            {
                return true;
            }
        }
        return false;
    }

    private static ChaiError errorForRejectedLogin( final ChaiException e )
    {
        switch ( e.getErrorCode() )
        {
            case INTRUDER_LOCKOUT:
            case PASSWORD_EXPIRED:
            case NEW_PASSWORD_REQUIRED:
                return e.getErrorCode();

            default:
                return ChaiError.PASSWORD_BADOLDPASSWORD;
        }
    }

    /**
     * Test for an ldap result code.  The provider implementations report either the numeric code or the name of the result.
     *
     * @param e          error to test
     * @param resultCode ldap result code
     * @param resultName ldap result name as given in RFC 4511
     * @return true if the error has the ldap result code
     */
    protected static boolean isLdapResult( final ChaiException e, final int resultCode, final String resultName )
    {
        if ( e.getMessage() == null )
        {
            return false;
        }
        final String message = e.getMessage().replaceAll( "[ _]", "" ).toLowerCase( Locale.ENGLISH );
        return message.contains( "errorcode" + resultCode + "-" )
                || message.contains( "errorcode" + resultCode + "]" )
                || message.contains( resultName.toLowerCase( Locale.ENGLISH ) );
    }

    @Override
    public void expirePassword()
            throws ChaiOperationException, ChaiUnavailableException
    {
    }

    @Override
    public ChaiPasswordPolicy getPasswordPolicy()
            throws ChaiUnavailableException, ChaiOperationException
    {
        return null;
    }

    @Override
    public boolean isPasswordExpired()
            throws ChaiUnavailableException, ChaiOperationException
    {
        return false;
    }

    @Override
    public Instant readLastLoginTime()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return null;
    }

    @Override
    public String readPassword()
            throws ChaiUnavailableException, ChaiOperationException
    {
        return null;
    }

    @Override
    public Instant readPasswordExpirationDate()
            throws ChaiUnavailableException, ChaiOperationException
    {
        return null;
    }

    @Override
    public boolean testPasswordPolicy( final String testPassword )
            throws ChaiUnavailableException, ChaiPasswordPolicyException
    {
        return true;
    }

    @Override
    public void unlockPassword()
            throws ChaiOperationException, ChaiUnavailableException
    {
    }

    @Override
    public boolean isPasswordLocked()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return false;
    }

    @Override
    public Instant readPasswordModificationDate()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return null;
    }

    @Override
    public boolean isAccountEnabled()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return !readBooleanAttribute( ATTR_LOGIN_DISABLED );
    }

    @Override
    public boolean isLocked()
            throws ChaiOperationException, ChaiUnavailableException
    {
        return this.isPasswordLocked();
    }

    @Override
    public Instant readAccountExpirationDate()
            throws ChaiUnavailableException, ChaiOperationException
    {
        return null;
    }

    @Override
    public boolean isAccountExpired()
            throws ChaiOperationException, ChaiUnavailableException
    {
        final Instant accountExpirationDate = readAccountExpirationDate();
        return accountExpirationDate != null && accountExpirationDate.isBefore( Instant.now() );
    }
}
