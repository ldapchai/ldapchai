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

package com.novell.ldapchai.impl.edir;

import com.novell.ldapchai.ChaiUser;
import com.novell.ldapchai.MockProvider;
import com.novell.ldapchai.cr.ChaiChallenge;
import com.novell.ldapchai.cr.Challenge;
import com.novell.ldapchai.exception.ChaiError;
import com.novell.ldapchai.exception.ChaiException;
import com.novell.ldapchai.exception.ChaiOperationException;
import com.novell.ldapchai.exception.ChaiUnavailableException;
import com.novell.ldapchai.impl.edir.entry.ext.PutLoginSecretRequest;
import com.novell.ldapchai.provider.DirectoryVendor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Locale;
import java.util.Map;

public class NmasResponseSetWriteTest
{
    private static boolean write( final ChaiException answerException )
            throws Exception
    {
        final Map<String, MockProvider.Handler> handlers = Collections.singletonMap( "extendedOperation", args ->
        {
            if ( answerException != null && args[0] instanceof PutLoginSecretRequest )
            {
                throw answerException;
            }
            return null;
        } );
        final ChaiUser user = MockProvider.newProvider( DirectoryVendor.EDIRECTORY, handlers ).getEntryFactory().newChaiUser( "cn=user" );
        final Challenge challenge = new ChaiChallenge( true, "question", 1, 255, true, 0, false );
        return NmasCrFactory.writeResponseSet(
                NmasCrFactory.newNmasResponseSet( Collections.singletonMap( challenge, "answer" ), Locale.ENGLISH, 0, user, "id" ) );
    }

    @Test
    public void failedAnswerWriteIsReported()
            throws Exception
    {
        Assertions.assertTrue( write( null ) );
        Assertions.assertFalse( write( new ChaiOperationException( "failed", ChaiError.UNKNOWN ) ) );
        Assertions.assertThrows( ChaiUnavailableException.class,
                () -> write( new ChaiUnavailableException( "connection lost", ChaiError.COMMUNICATION ) ) );
    }
}
