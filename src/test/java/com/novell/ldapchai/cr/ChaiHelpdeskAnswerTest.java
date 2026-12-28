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

package com.novell.ldapchai.cr;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class ChaiHelpdeskAnswerTest
{
    @Test
    public void ordinaryQuestion()
            throws Exception
    {
        assertRoundTrip( "question" );
    }

    @Test
    public void questionWithSupplementaryCharacter()
            throws Exception
    {
        assertRoundTrip( "question " + new String( Character.toChars( 0x1F600 ) ) );
    }

    private static void assertRoundTrip( final String question )
            throws Exception
    {
        final Answer answer = AnswerFactory.newAnswer( AnswerConfiguration.builder()
                .formatType( Answer.FormatType.HELPDESK )
                .challengeText( question )
                .build(), "answer" );
        final HelpdeskAnswer readAnswer = ( HelpdeskAnswer ) AnswerFactory.fromXml( answer.toXml(), false, question );
        Assertions.assertEquals( "answer", readAnswer.answerText() );
    }
}
