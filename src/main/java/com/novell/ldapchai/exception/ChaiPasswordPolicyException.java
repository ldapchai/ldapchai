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

package com.novell.ldapchai.exception;

/**
 * Password policy exceptions.  Thrown when a password does not match a password policy
 * for some reason.
 *
 * @author Jason D. Rivard
 */
public class ChaiPasswordPolicyException extends ChaiOperationException
{
    public ChaiPasswordPolicyException( final String message, final ChaiError errorCode )
    {
        super( message, errorCode );
    }

    public ChaiPasswordPolicyException( final String message, final ChaiError errorCode, final Throwable cause )
    {
        super( message, errorCode, cause );
    }

    public static ChaiPasswordPolicyException forErrorMessage( final String errorMessage )
    {
        return new ChaiPasswordPolicyException( errorMessage, ChaiErrors.getErrorForMessage( errorMessage ) );
    }

    public static ChaiPasswordPolicyException forErrorMessage( final String errorMessage, final Throwable cause )
    {
        return new ChaiPasswordPolicyException( errorMessage, ChaiErrors.getErrorForMessage( errorMessage ), cause );
    }
}

