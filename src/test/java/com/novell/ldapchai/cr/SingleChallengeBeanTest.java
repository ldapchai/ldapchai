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

import com.novell.ldapchai.cr.bean.AnswerBean;
import com.novell.ldapchai.cr.bean.ChallengeBean;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Locale;

public class SingleChallengeBeanTest
{
    @Test
    public void caseInsensitiveSettingIsKept()
            throws Exception
    {
        final AnswerBean answer = new AnswerBean( Answer.FormatType.TEXT, "Blue", null, null, 0, true );
        final ChallengeBean challenge = new ChallengeBean( "question", 1, 255, true, true, 0, false, answer );
        final ChaiResponseSet responseSet = ChaiCrFactory.newChaiResponseSet(
                Collections.singletonList( challenge ), Collections.emptyList(), Locale.ENGLISH, 0, "id" );

        Assertions.assertTrue( responseSet.test( Collections.singletonMap( ChaiChallenge.fromChallengeBean( challenge ), "blue" ) ) );
    }
}
