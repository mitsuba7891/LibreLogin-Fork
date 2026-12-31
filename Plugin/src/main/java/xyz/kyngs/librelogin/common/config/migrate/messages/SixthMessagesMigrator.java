/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 */

package xyz.kyngs.librelogin.common.config.migrate.messages;

import xyz.kyngs.librelogin.api.Logger;
import xyz.kyngs.librelogin.common.config.ConfigurateHelper;
import xyz.kyngs.librelogin.common.config.migrate.ConfigurationMigrator;

/**
 * Turns {@code syntax.login} into the dynamic {@code %2fa%} form (the same
 * marker {@link FourthMessagesMigrator} introduced for the login prompts) so
 * the {@code [2fa_code]} hint in {@code Usage: /login ...} only shows for
 * accounts that actually have two factor enabled. Only the untouched default
 * is rewritten, so customised syntax texts are preserved.
 */
public class SixthMessagesMigrator implements ConfigurationMigrator {

    private static final String OLD_SYNTAX_LOGIN = "<password> [2fa_code]";

    private static final String NEW_SYNTAX_LOGIN = "<password>%2fa%";

    @Override
    public void migrate(ConfigurateHelper helper, Logger logger) {
        var message = helper.getString("syntax.login");
        if (OLD_SYNTAX_LOGIN.equals(message)) {
            helper.set("syntax.login", NEW_SYNTAX_LOGIN);
        }
    }
}
