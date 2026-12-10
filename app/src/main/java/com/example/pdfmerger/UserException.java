package com.example.pdfmerger;

import java.io.IOException;
import java.util.Arrays;

/** An expected failure whose explanation is shown to the user in the current UI language. */
final class UserException extends IOException {
    final Msg msg;

    UserException(int res, Object... args) {
        super("resource " + res + (args == null || args.length == 0 ? "" : " " + Arrays.toString(args)));
        msg = new Msg(res, args);
    }
}
