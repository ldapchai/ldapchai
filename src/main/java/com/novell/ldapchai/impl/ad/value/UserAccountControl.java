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

package com.novell.ldapchai.impl.ad.value;

import com.novell.ldapchai.util.internal.StringHelper;

public class UserAccountControl
{
    public enum UACBit
    {
        ACCOUNT_DISABLED( 0x2 ),
        ACCOUNT_LOCKOUT( 0x10 ),
        PASSWORD_EXPIRED( 0x800000 ),
        PASSWORD_CANT_CHANGE( 0x40 ),
        DONT_EXPIRE_PASSWORD( 0x10000 ),;

        UACBit( final int bitValue )
        {
            this.bitValue = bitValue;
        }

        private final int bitValue;

        public int bitValue()
        {
            return bitValue;
        }
    }

    private final int uacValue;

    public UserAccountControl( final String uacValue )
    {
        this.uacValue = StringHelper.convertStrToInt( uacValue, 0 );
    }

    public UserAccountControl( final int uacValue )
    {
        this.uacValue = uacValue;
    }

    public boolean isAccountLockout()
    {
        return isBit( UACBit.ACCOUNT_LOCKOUT );
    }

    public boolean isAccountActive()
    {
        // the flag is ADS_UF_ACCOUNTDISABLE, which is set when the account is not active
        return !isBit( UACBit.ACCOUNT_DISABLED );
    }

    public boolean isPasswordCantChange()
    {
        return isBit( UACBit.PASSWORD_CANT_CHANGE );
    }

    public boolean isPasswordExpired()
    {
        return isBit( UACBit.PASSWORD_EXPIRED );
    }

    public boolean isPasswordNeverExpires()
    {
        return isBit( UACBit.DONT_EXPIRE_PASSWORD );
    }

    public boolean isBit( final UACBit uacBit )
    {
        return ( uacValue & uacBit.bitValue() ) == uacBit.bitValue();
    }
}
