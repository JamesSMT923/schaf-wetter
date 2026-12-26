package de.schafwetter;

import android.content.*;
import android.content.pm.PackageInstaller;

/** Rückmeldung von Android zur Update-Installation: zeigt die Bestätigungsabfrage an. */
public class InstallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) { Intent a = i.getParcelableExtra(Intent.EXTRA_INTENT); if (a != null) c.startActivity(a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        else if (st != PackageInstaller.STATUS_SUCCESS) android.util.Log.w("SchafWetter", "Update nicht installiert: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
    }
}
