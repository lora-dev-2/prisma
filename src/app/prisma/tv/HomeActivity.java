package app.prisma.tv;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

/** Tela inicial da Prisma. */
public class HomeActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView t = new TextView(this);
        t.setText("Prisma");
        t.setTextSize(64);
        t.setTextColor(Color.rgb(13, 18, 32));
        t.setBackgroundColor(Color.rgb(243, 244, 247));
        t.setGravity(Gravity.CENTER);
        setContentView(t);
    }

    @Override
    public void onBackPressed() {
        // Na tela inicial, Voltar não faz nada.
    }
}
