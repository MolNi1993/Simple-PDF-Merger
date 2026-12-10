package com.example.pdfmerger;

import android.content.Context;

/** A user-facing text that is rendered in the current UI language only when it is shown. */
final class Msg {
    final int res;
    final Object[] args;

    Msg(int res, Object... args) { this.res = res; this.args = args == null ? new Object[0] : args; }

    /** Wraps text that comes from outside the app (for example a system error message). */
    static Msg raw(String text) { return new Msg(R.string.raw_text, text == null ? "" : text); }

    String render(Context context) {
        if (args.length == 0) return context.getString(res);
        Object[] values = new Object[args.length];
        for (int i = 0; i < args.length; i++) values[i] = args[i] instanceof Msg ? ((Msg) args[i]).render(context) : args[i];
        return context.getString(res, values);
    }
}
