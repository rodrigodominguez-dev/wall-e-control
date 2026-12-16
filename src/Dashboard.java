package dev.reviva.robot;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.text.InputFilter;
import java.time.*;
import java.util.*;

final class Dashboard {
    final Main a;
    final SharedPreferences pref;
    final LinearLayout[] pages=new LinearLayout[5],tabs=new LinearLayout[5];
    final Art[] icons=new Art[5];
    final TextView[] titles=new TextView[5];
    final ScrollView scroll;
    final LinearLayout bar,details;
    final TextView nickname,source,local,battery,motion,notice,time,feedback,capabilities;
    final Art robot;
    final Button update;
    final ProgressBar loading;
    final Map<Cloud.Control,java.util.List<Button>> shortcuts=new EnumMap<>(Cloud.Control.class);
    TextView water,reasons,result,log;
    int active;
    boolean dark;
    String t(String p,String e,String s){return a.t(p,e,s);}
    int dp(int v){return a.dp(v);}
    LinearLayout layout(int direction){
        LinearLayout v=new LinearLayout(a);v.setOrientation(direction);return v;
    }
    TextView title(LinearLayout box,String s,int size){
        TextView v=a.line(box,s,size,a.ink);v.setTypeface(Typeface.create("sans-serif-medium",0));return v;
    }
    TextView note(LinearLayout b,String s){return a.line(b,s,14,a.muted);}
    Button secondary(LinearLayout parent,String text){
        Button b=a.button(parent,text);b.setBackground(a.shape(dark?0xff23443f:0xffd5f3eb));b.setTextColor(a.accent);return b;
    }
    Dashboard(Main owner){
        a=owner;pref=a.getSharedPreferences("appearance",0);
        a.language=pref.getString("lang",Locale.getDefault().getLanguage());
        int mode=pref.getInt("theme",0);
        dark=mode==2||(mode==0&&(a.getResources().getConfiguration().uiMode&48)==32);
        a.ink=dark?0xfff0f7fa:0xff102e37;a.muted=dark?0xffafc6cf:0xff49616c;
        a.colorPanel=dark?0xff172c35:0xffffffff;a.accent=dark?0xff72e1c1:0xff006957;
        a.setTheme(dark?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
        int bg=dark?0xff091921:0xfff0f6f5;
        LinearLayout frame=layout(1);frame.setBackgroundColor(bg);
        Window window=a.getWindow();
        if(Build.VERSION.SDK_INT>=30)window.setDecorFitsSystemWindows(false);
        window.setStatusBarColor(bg);window.setNavigationBarColor(a.colorPanel);
        window.getDecorView().setSystemUiVisibility(dark?0:8192|16);
        frame.setOnApplyWindowInsetsListener((v,w)->{
            if(Build.VERSION.SDK_INT>=30){
                android.graphics.Insets i=w.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(i.left,i.top,i.right,i.bottom);
            }else v.setPadding(w.getSystemWindowInsetLeft(),w.getSystemWindowInsetTop(),w.getSystemWindowInsetRight(),w.getSystemWindowInsetBottom());
            return w;
        });
        scroll=new Pull(a);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        frame.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout stack=layout(1);scroll.addView(stack);
        bar=layout(0);bar.setBackgroundColor(a.colorPanel);bar.setElevation(dp(5));bar.setPadding(dp(3),dp(9),dp(3),dp(8));frame.addView(bar,-1,-2);
        String[] names={t("Início","Home","Inicio"),t("Controle","Control","Control"),t("Histórico","History","Historial"),t("Agenda","Schedules","Agenda"),t("Ajustes","Settings","Ajustes")};
        for(int i=0;i<5;i++){
            final int index=i;
            LinearLayout page=pages[i]=layout(1);page.setPadding(dp(16),dp(8),dp(16),dp(20));stack.addView(page,-1,-2);
            LinearLayout tab=tabs[i]=layout(1);tab.setGravity(Gravity.CENTER);tab.setMinimumHeight(dp(55));
            tab.setOnClickListener(v->select(index));bar.addView(tab,new LinearLayout.LayoutParams(0,-2,1));
            icons[i]=new Art(a,i,a.muted);icons[i].setPadding(0,0,0,0);tab.addView(icons[i],dp(50),dp(30));
            TextView label=titles[i]=a.line(tab,names[i],11,a.muted);label.setGravity(Gravity.CENTER);label.setPadding(0,dp(4),0,0);
            label.setMaxLines(1);label.setAutoSizeTextTypeUniformWithConfiguration(9,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            label.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(24)));
            if(i>0)title(page,i==4?t("Configurações","Settings","Configuración"):i==3?t("Agendamentos","Schedules","Programación"):names[i],27);
        }
        a.setContentView(frame);frame.requestApplyInsets();
        LinearLayout home=pages[0];
        a.line(home,"WALL-E CONTROL     /     0.10",12,a.accent).setLetterSpacing(.12f);
        nickname=title(home,pref.getString("name","Wall-E"),32);
        local=note(home,"");local.setVisibility(View.GONE);
        source=note(home,t("Sem conexão verificada","Connection unverified","Conexión sin verificar"));
        LinearLayout hero=a.box(home);hero.setGravity(Gravity.CENTER_HORIZONTAL);
        LinearLayout row=layout(0);row.setGravity(Gravity.CENTER_VERTICAL);hero.addView(row,-1,-2);
        robot=new Art(a,5,a.accent);row.addView(robot,dp(100),dp(100));
        LinearLayout summary=layout(1);summary.setGravity(Gravity.CENTER);
        row.addView(summary,new LinearLayout.LayoutParams(0,-2,1));
        battery=title(summary,t("Bateria  —","Battery  —","Batería  —"),21);
        motion=title(summary,t("Aguardando dados","Waiting for data","Esperando datos"),17);
        battery.setGravity(Gravity.CENTER);motion.setGravity(Gravity.CENTER);
        time=note(hero,"");time.setGravity(Gravity.CENTER);
        notice=note(home,"");notice.setPadding(dp(16),dp(14),dp(16),dp(14));
        notice.setVisibility(View.GONE);
        loading=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        loading.setIndeterminate(true);loading.setVisibility(View.INVISIBLE);home.addView(loading,-1,dp(5));
        update=a.button(home,t("Atualizar agora","Refresh now","Actualizar ahora"));
        update.setOnClickListener(v->a.panel.manual());
        feedback=note(home,t("Conecte o SmartThings para consultar o estado.","Connect SmartThings to read status.","Conecta SmartThings para consultar el estado."));
        LinearLayout quick=a.box(home);
        title(quick,t("Atalhos","Quick actions","Atajos"),17);
        row(quick,t("Iniciar","Start","Iniciar"),t("Pausar","Pause","Pausar"),t("Base","Dock","Base"));
        note(quick,t("Início direto só com autorização e estado recente. Confira a área antes de tocar.","Direct start requires permission and fresh state. Check the area first.","Inicio directo con autorización y estado reciente. Verifica la zona antes de tocar."));
        details=layout(1);home.addView(details,-1,-2);
        controls();
        LinearLayout book=a.box(pages[2]);
        title(book,t("Comandos · SmartThings","Commands · SmartThings","Comandos · SmartThings"),19);
        note(book,t("Últimos 50 envios neste celular","Last 50 submissions on this phone","Últimos 50 envíos en este teléfono"));
        log=note(book,"");
        for(int i=3;i<4;i++){
            LinearLayout future=a.box(pages[i]);Art art=new Art(a,i,a.accent);future.addView(art,dp(48),dp(48));
            title(future,t("Em breve","Coming soon","Próximamente"),21);
            note(future,i==2?t("O histórico de limpeza ainda não está disponível.","Cleaning history is unavailable.","Historial de limpieza no disponible."):t("Seus agendamentos originais permanecem no POWERbot-E.","Original schedules remain in POWERbot-E.","Tus horarios siguen en POWERbot-E."));
        }
        a.root=pages[4];
        LinearLayout settings=a.box(a.root);title(settings,t("Meu robô","My robot","Mi robot"),20);
        secondary(settings,t("Editar nome","Rename","Cambiar nombre")).setOnClickListener(v->rename());
        secondary(settings,t("Assistente de conexão","Connection guide","Guía de conexión")).setOnClickListener(v->guide());
        secondary(settings,t("Tema","Theme","Tema")).setOnClickListener(v->theme());
        secondary(settings,t("Idioma","Language","Idioma")).setOnClickListener(v->language());
        capabilities=note(pages[1],t("Conecte o SmartThings para consultar os recursos declarados.","Connect SmartThings to inspect capabilities.","Conecta SmartThings para consultar funciones."));
        select(0);
    }
    void select(int page){
        active=page;if(page==2&&a.ui!=null)Journal.render(a);
        for(int i=0;i<5;i++){
            boolean on=i==page;
            pages[i].setVisibility(on?View.VISIBLE:View.GONE);tabs[i].setSelected(on);
            titles[i].setTextColor(on?a.accent:a.muted);icons[i].tint=on?a.accent:a.muted;
            icons[i].setBackground(on?a.shape(dark?0xff214b43:0xffc4f2e2):null);icons[i].invalidate();
        }
        scroll.scrollTo(0,0);scroll.post(()->scroll.scrollTo(0,0));View v=pages[page];v.animate().cancel();v.setAlpha(.3f);v.setTranslationY(dp(6));v.animate().alpha(1).translationY(0).setDuration(180).start();
    }
    void guide(){
        new AlertDialog.Builder(a).setTitle(t("Conecte seu robô","Connect your robot","Conecta tu robot"))
          .setMessage(t("Mantenha o pareamento no POWERbot-E. Se o robô já aparece no SmartThings, escolha a nuvem para ler o estado. Para testar o robô sem nuvem, mantenha o celular no Wi-Fi de casa e abra o assistente Wi-Fi.","Keep the original pairing. Choose SmartThings for a linked robot or search on the same Wi-Fi to discover it.","Conserva la vinculación. Elige SmartThings si ya está vinculado o busca en la misma red Wi-Fi."))
          .setPositiveButton("SmartThings",(d,i)->{select(4);a.panel.prompt();})
          .setNegativeButton("Wi-Fi",(d,i)->{select(4);pref.edit().putBoolean("localSearch",true).apply();a.start();scroll.post(()->scroll.smoothScrollTo(0,0));})
          .setNeutralButton(t("Depois","Later","Luego"),null).show();
        pref.edit().putBoolean("guided",true).apply();
    }
    void rename(){
        EditText edit=new EditText(a);edit.setText(nickname.getText());edit.setSingleLine();edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        new AlertDialog.Builder(a).setTitle(t("Nome do robô","Robot name","Nombre del robot")).setView(edit)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton("OK",(d,i)->{
                String name=edit.getText().toString().trim();if(!name.isEmpty()){nickname.setText(name);pref.edit().putString("name",name).apply();}
            }).show();
    }
    void theme(){
        new AlertDialog.Builder(a).setTitle(t("Tema","Theme","Tema")).setSingleChoiceItems(new String[]{t("Sistema","System","Sistema"),t("Claro","Light","Claro"),t("Escuro","Dark","Oscuro")},pref.getInt("theme",0),(d,i)->{
            pref.edit().putInt("theme",i).apply();d.dismiss();a.recreate();
        }).show();
    }
    void language(){
        new AlertDialog.Builder(a).setTitle(t("Idioma","Language","Idioma")).setItems(new String[]{"Português","English","Español"},(d,i)->{
            pref.edit().putString("lang",new String[]{"pt","en","es"}[i]).apply();a.recreate();
        }).show();
    }
    void controls(){
        note(pages[1],t("Token com leitura e execução. Confirme cada teste perto do robô.","Read and execute token. Confirm each test near the robot.","Token de lectura y ejecución. Confirma cada prueba cerca del robot.")+"  r:devices:*  +  x:devices:*");
        group(t("Limpeza","Cleaning","Limpieza"),t("Iniciar","Start","Iniciar"),t("Pausar","Pause","Pausar"),t("Base","Dock","Base"));
        reasons=note(pages[1],"");
        secondary(pages[1],t("Teste supervisionado","Supervised test","Prueba supervisada")).setOnClickListener(v->a.panel.trials());
        note(pages[1],t("Com dados antigos, confira o robô pessoalmente. Parar pode encerrar o ciclo.","With old reports, check in person. Stop may end the cycle.","Con datos antiguos, verifica en persona. Detener puede terminar el ciclo."));
        result=note(pages[1],"");
        secondary(pages[1],t("Registrar resultado do último comando","Record last command result","Registrar resultado del último comando")).setOnClickListener(v->a.panel.observe(t("Resultado físico","Physical result","Resultado físico")));
        actions(null,null,false);
        LinearLayout pad=a.box(pages[1]);title(pad,t("Direção","Direction","Dirección"),18);
        note(pad,t("Sem comando direcional validado","Direction unverified","Dirección sin validar"));
        row(pad,"","↑","");row(pad,"←","■","→");row(pad,"","↓","");
        group(t("Modo","Mode","Modo"),t("Automático","Auto","Automático"),t("Zigue-zague","Zigzag","Zigzag"),t("Limite","Edge","Bordes"),t("Pontual","Spot","Puntual"));
        group(t("Sucção","Suction","Succión"),t("Mínima","Low","Mínima"),t("Padrão","Normal","Normal"),t("Máxima","High","Máxima"));
        water=note(pages[1],t("Água · suporte não confirmado","Water · support unconfirmed","Agua · sin confirmar"));
    }
    void group(String name,String... labels){
        LinearLayout card=a.box(pages[1]);title(card,name,18);
        if(!labels[0].equals(t("Iniciar","Start","Iniciar")))note(card,labels.length==4?t("Modos sem equivalência confirmada","Modes not mapped","Modos sin equivalencia"):t("Níveis sem calibração confirmada","Levels unverified","Niveles sin validar"));
        if(labels.length==4){row(card,labels[0],labels[1]);row(card,labels[2],labels[3]);}else row(card,labels);
    }
    void row(LinearLayout b,String... labels){
        LinearLayout row=layout(0);b.addView(row,-1,-2);
        int index=0;
        for(String s:labels){
            Button v=new Button(a);v.setAllCaps(false);v.setText(s);v.setEnabled(false);v.setTextColor(a.muted);
            v.setTextSize(s.length()==1?23:14);v.setPadding(dp(4),0,dp(4),0);v.setBackground(a.shape(dark?0xff263c46:0xffeaf0f2));
            if(labels.length==3&&labels[0].equals(t("Iniciar","Start","Iniciar"))){
                Cloud.Control action=new Cloud.Control[]{Cloud.Control.CLEAN,Cloud.Control.PAUSE,Cloud.Control.HOME}[index++];
                shortcuts.computeIfAbsent(action,k->new ArrayList<>()).add(v);
                v.setOnClickListener(ignored->a.panel.command(action,s));
            }
            if(s.isEmpty())v.setVisibility(View.INVISIBLE);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));row.addView(v,lp);
        }
    }
    String explanation(Actions.Block b,Cloud.Control action,Profile device){
        if(a.panel!=null&&a.panel.pending)return t("Consultando…","Checking…","Consultando…");
        if(a.panel!=null&&a.panel.prefs.getBoolean("denied",false))return t("Acesso negado. Renove o token com execução.","Access denied. Renew execution rights.","Acceso denegado. Renueva el permiso.");
        switch(b){
            case DEVICE:return t("Conecte o SmartThings nos ajustes.","Connect in Settings.","Conecta en Ajustes.");
            case HEALTH:return a.panel==null?"SmartThings":a.panel.healthText();
            case NO_STATE:return t("Sem leitura do estado necessário","Required state missing","Falta el estado requerido");
            case OLD:return t("Leitura antiga ou sem horário. Atualize.","Old or undated. Refresh.","Dato antiguo o sin hora. Actualiza.");
            case NOT_LISTED:return t("O robô não oferece agora","Currently unavailable","No disponible ahora")+" · "+Actions.name(action);
            case UNSUPPORTED:return t("Perfil sem comando compatível","No compatible command","Sin comando compatible")+" · "+Actions.name(action);
            case STATE:return t("Estado incompatível","Incompatible state","Estado incompatible");
            default:return t("Teste individual","Individual test","Prueba individual")+" · "+Actions.route(device,action);
        }
    }
    void actions(Profile device,Reading data,boolean online){
        StringBuilder info=new StringBuilder();
        for(Cloud.Control action:shortcuts.keySet()){
            Instant now=Instant.now();
            Actions.Block block=Actions.reason(device,data,online,action,now);
            boolean attended=device!=null&&a.panel!=null&&device==a.panel.profile&&a.panel.attendedClean(action);
            boolean supervised=attended||Trial.cleanShortcut(device,data,online,action,now);
            boolean enabled=(supervised||block==Actions.Block.READY)&&(a.panel==null||!a.panel.prefs.getBoolean("denied",false));
            String label=shortcuts.get(action).get(0).getText().toString();
            boolean direct=enabled&&supervised&&a.panel!=null&&a.panel.directReady(device,data,action,now);
            String hint=attended?t("Nuvem offline · tentar presencialmente","Cloud offline · try in person","Nube sin conexión · probar en persona"):direct?t("Um toque · modo automático","One tap · automatic","Un toque · automático"):enabled&&supervised?t("Confirmar presencialmente · automático","Confirm in person · automatic","Confirmar en persona · automático"):explanation(block,action,device);
            info.append(label).append(" — ").append(hint).append("\n");
            for(Button v:shortcuts.get(action)){
                v.setContentDescription(label+" · "+hint);
                v.setEnabled(enabled);v.setAlpha(enabled?1f:.65f);
                v.setTextColor(enabled?0xff052625:a.muted);
                v.setBackground(a.shape(enabled?0xff62e4ca:dark?0xff263c46:0xffeaf0f2));
            }
        }
        if(reasons!=null)reasons.setText(info.toString().trim());
    }
    void clear(String msg){
        suspend();notice.setVisibility(View.GONE);
        actions(null,null,false);
        details.removeAllViews();robot.level=-1;robot.invalidate();battery.setText(t("Bateria  —","Battery  —","Batería  —"));
        time.setText("");notice.setVisibility(View.GONE);motion.setText(t("Sem leitura","No reading","Sin lectura"));
        source.setText(t("Estado desconhecido","Unknown status","Estado desconocido"));feedback.setText(msg);
    }
    String field(String key){
        switch(key){
            case "battery":return t("Bateria","Battery","Batería");
            case "robotCleanerMovement":return t("Movimento","Movement","Movimiento");
            case "robotCleanerCleaningMode":return t("Modo de limpeza","Cleaning mode","Modo de limpieza");
            case "robotCleanerOperatingState":case "operationalState":return t("Operação","Operation","Operación");
            case "robotCleanerTurboMode":return "Turbo";
            case "robotCleanerWaterLevel":return t("Água","Water","Agua");
            default:return t("Sucção","Suction","Succión");
        }
    }
    void render(Reading reading,String health,String label){
        source.setText(t("Nuvem","Cloud","Nube")+"  ·  "+label+"  ·  "+health);
        time.setText(t("Consulta","Checked","Consulta")+"   "+Reading.date(reading.fetched)+"\n"+t("Último registro","Latest report","Último registro")+"   "+Reading.date(reading.newest())+"\n"+field("battery")+"   "+Reading.date(reading.items.containsKey("battery")?reading.items.get("battery").time:null)+"\n"+field(Actions.MOV)+"   "+Reading.date(reading.lastMotion()));
        display(reading,true);
    }
    Reading shown;
    final Runnable expiry=()->{if(shown!=null)display(shown,false);};
    void suspend(){
        motion.removeCallbacks(expiry);shown=null;
        robot.animate().cancel();robot.setRotation(0);robot.level=-1;robot.invalidate();
        battery.setText(field("battery")+"  —");
        motion.setText(t("Estado atual desconhecido","Current state unknown","Estado actual desconocido"));
        notice.setVisibility(View.VISIBLE);
        notice.setText(t("Apenas histórico · aguardando nova leitura","History only · awaiting new report","Solo historial · esperando lectura"));
    }
    void display(Reading reading,boolean animate){
        shown=reading;motion.removeCallbacks(expiry);
        Instant now=Instant.now();
        long delay=reading.untilExpiry(now);
        if(delay!=Long.MAX_VALUE)motion.postDelayed(expiry,Math.max(1,delay));
        details.removeAllViews();boolean stale=false,unknown=false;
        Reading.Item power=reading.recent("battery",now),move=reading.movement(now);
        if(animate&&move!=null&&("running".equals(move.raw)||"cleaning".equals(move.raw))){
            robot.animate().rotationBy(12f).setDuration(240).withEndAction(()->robot.animate().rotation(0).setDuration(300).start()).start();
        }
        robot.level=power==null?-1:Integer.parseInt(power.raw);
        robot.tint=a.accent;robot.invalidate();
        battery.setText(field("battery")+"  "+(power==null?"—":power.raw+"%"));
        motion.setText(move==null?t("Estado atual desconhecido","Current state unknown","Estado actual desconocido"):Reading.translate(move.raw,a.language));
        LinearLayout box=a.box(details);title(box,t("Últimos registros","Last reports","Últimos registros"),19);
        for(Reading.Item item:reading.items.values()){
            Reading.Age age=item.time!=null&&item.time.isAfter(reading.fetched)?Reading.Age.UNKNOWN:item.age(now);stale|=age==Reading.Age.OLD;unknown|=age==Reading.Age.UNKNOWN;
            String value=item.key.equals("battery")?item.raw+"%":Reading.translate(item.raw,a.language);
            title(box,field(item.key)+"   ·   "+value,16);
            String tag=age==Reading.Age.RECENT?t("Recente","Recent","Reciente"):age==Reading.Age.OLD?t("Antigo","Old","Antiguo"):t("Hora incerta","Time unknown","Hora incierta");
            a.line(box,tag+"   "+Reading.date(item.time),13,age==Reading.Age.RECENT?a.accent:dark?0xffffca88:0xff894707);
        }
        notice.setVisibility(View.VISIBLE);notice.setTextColor(stale||unknown?(dark?0xffffd9a4:0xff733c00):a.accent);
        notice.setBackground(a.shape(stale||unknown?(dark?0xff48321a:0xffffe9ca):(dark?0xff193d38:0xffdaf5ed)));
        notice.setText(stale?t("Registros com mais de 5 min aparecem apenas no histórico abaixo.","Old data · some reports exceed 5 min. Current state may differ.","Datos antiguos · hay registros de más de 5 min. El estado puede variar."):unknown?t("Horário incerto em uma ou mais leituras.","Some timestamps are uncertain.","Hay horas sin confirmar."):t("Registros recentes da nuvem · sem confirmação em tempo real.","Recent cloud reports · live state unverified.","Datos recientes de la nube · sin verificación en vivo."));
    }
}
