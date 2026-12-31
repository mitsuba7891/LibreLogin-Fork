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
 * Restyles the 2FA setup messages: centred multi-line banner for
 * {@code totp-show-info} and a centred, click-to-copy layout for
 * {@code totp-manual-info} (the secret and provisioning URI become clickable
 * buttons at runtime). Only messages that still hold the previous defaults are
 * rewritten, so customised texts are preserved.
 */
public class FifthMessagesMigrator implements ConfigurationMigrator {

    private static final String OLD_SHOW_INFO = """
            Please scan the QR code on the map into your 2FA app. For example, Google Authenticator or Authy.
            When you are complete, please execute the /2faconfirm <code> command to finish the process.
            Disconnect to abort.""";

    private static final String NEW_SHOW_INFO = """
            [center]<gradient:#f7d94c:#f5576c><bold>TWO-FACTOR SETUP</bold></gradient>
            [center]<gray>Scan the QR code on the map with your 2FA app,
            [center]<gray>for example Google Authenticator or Authy.
            [center]<yellow>/2faconfirm <code></yellow> <gray>to finish the setup.
            [center]<dark_gray>Disconnecting aborts the process.""";

    private static final String OLD_GENERATING = "Generating 2FA code...";

    private static final String NEW_GENERATING = "[center]<yellow>Generating 2FA code...";

    private static final String OLD_MANUAL_INFO =
            "Manual setup: enter this secret in your authenticator: &e%secret%\n"
                    + "&fOr use this provisioning URI: &e%uri%";

    /** Multi-line layout shipped briefly between the original and the buttons. */
    private static final String INTERMEDIATE_MANUAL_INFO = """
            [center]<gray>Or set it up manually with this secret:
            [center]<yellow><bold>%secret%</bold></yellow> <dark_gray>(click to copy)</dark_gray>
            [center]<gray>Provisioning URI: <aqua><underlined>%uri%</underlined></aqua> <dark_gray>(click to copy)</dark_gray>""";

    private static final String NEW_MANUAL_INFO =
            "[center]<gray>Or set it up manually: <yellow><bold>%secret%</bold></yellow>"
                    + " <dark_gray>|</dark_gray> <aqua><underlined>%uri%</underlined></aqua>";

    @Override
    public void migrate(ConfigurateHelper helper, Logger logger) {
        replaceIfDefault(helper, "totp-show-info", OLD_SHOW_INFO, NEW_SHOW_INFO);
        replaceIfDefault(helper, "totp-generating", OLD_GENERATING, NEW_GENERATING);
        replaceIfDefault(helper, "totp-manual-info", OLD_MANUAL_INFO, NEW_MANUAL_INFO);
        replaceIfDefault(helper, "totp-manual-info", INTERMEDIATE_MANUAL_INFO, NEW_MANUAL_INFO);
    }

    private void replaceIfDefault(ConfigurateHelper helper, String key, String oldDefault, String newDefault) {
        var message = helper.getString(key);
        if (message != null && message.equals(oldDefault)) {
            helper.set(key, newDefault);
        }
    }
}
