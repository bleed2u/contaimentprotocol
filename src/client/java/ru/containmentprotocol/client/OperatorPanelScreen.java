package ru.containmentprotocol.client;

import ru.containmentprotocol.client.hud.Ui;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import ru.containmentprotocol.operator.OperatorPanelSystem;

public final class OperatorPanelScreen extends Screen {
    private static final int BG = 0xF0101418, PANEL = Ui.SURFACE, LINE = Ui.LINE;
    private static final int AMBER = Ui.AMBER, MUTED = Ui.GREY, WHITE = Ui.WHITE;
    private int page = 0;

    public OperatorPanelScreen() { super(Text.literal("EIDOS // OPERATOR CONTROL")); }

    private void action(String id) {
        var buf = PacketByteBufs.create();
        buf.writeString(id, 64);
        ClientPlayNetworking.send(OperatorPanelSystem.ACTION, buf);
    }

    @Override
    protected void init() {
        clearChildren();
        int panelW = Math.min(520, width - 32);
        int left = (width - panelW) / 2;
        int top = Math.max(28, (height - 320) / 2);
        int tabY = top + 42;
        addDrawableChild(button(left + 10, tabY, 96, "ОПЕРАЦИЯ", () -> { page = 0; init(); }));
        addDrawableChild(button(left + 110, tabY, 96, "ОБЪЕКТЫ BIO", () -> { page = 1; init(); }));
        addDrawableChild(button(left + 210, tabY, 96, "ЭКОНОМИКА", () -> { page = 2; init(); }));
        addDrawableChild(button(left + 310, tabY, 96, "ТЕСТЫ", () -> { page = 3; init(); }));
        addDrawableChild(button(left + 410, tabY, 96, "АРСЕНАЛ", () -> { page = 4; init(); }));

        int x1 = left + 14, x2 = left + 264, y = tabY + 34, bw = 238, bh = 22, gap = 6;
        if (page == 0) {
            addAction(x1,y,bw,bh,"ЗАПУСТИТЬ ЭКСПЕДИЦИЮ","exp_start");
            addAction(x2,y,bw,bh,"НАЧАТЬ ИССЛЕДОВАНИЕ","exp_explore");
            addAction(x1,y+28,bw,bh,"НАЧАТЬ ЭВАКУАЦИЮ","exp_extract");
            addAction(x2,y+28,bw,bh,"СБРОСИТЬ ЭКСПЕДИЦИЮ","exp_reset");
            addAction(x1,y+64,bw,bh,"КОМПЛЕКС: БИОС","facility_bios");
            addAction(x2,y+64,bw,bh,"КОМПЛЕКС: ГЕНЕЗИС","facility_genesis");
            addAction(x1,y+92,bw,bh,"ВОССТАНОВИТЬ ПИТАНИЕ","power_on");
            addAction(x2,y+92,bw,bh,"ОТКЛЮЧИТЬ ПИТАНИЕ","power_off");
            addAction(x1,y+128,bw,bh,"РАЗМЕСТИТЬ КОНТЕЙНЕР С ОБРАЗЦАМИ","loot_place");
            addAction(x2,y+128,bw,bh,"ПРОДАТЬ ТЕСТОВЫЙ ГРУЗ","sample_sell");
            addAction(x1,y+158,154,bh,"ДВЕРЬ: ДОСТУП I","door_set_1");
            addAction(x1+160,y+158,154,bh,"ДВЕРЬ: ДОСТУП II","door_set_2");
            addAction(x2,y+158,154,bh,"ДВЕРЬ: ДОСТУП III","door_set_3");
            addAction(x2+160,y+158,78,bh,"СНЯТЬ","door_clear");
            addAction(x1,y+186,bw,bh,"ОТМЕТИТЬ КОНТЕЙНЕР ПОД ОБРАЗЦЫ","loot_mark");
            addAction(x2,y+186,bw,bh,"СНЯТЬ ОТМЕТКУ С КОНТЕЙНЕРА","loot_unmark");
        } else if (page == 1) {
            String[] names = {"BIO-01 // НАБЛЮДАТЕЛЬ","BIO-02 // ЭХО","BIO-03 // СЛЕПОЙ","BIO-04 // ГРУЗЧИК",
                    "BIO-05 // ПУСТОЙ","BIO-07 // ИНКУБАТОР","BIO-08 // НОСИТЕЛЬ","МАЛЫЙ ПАРАЗИТ"};
            String[] ids = {"spawn_bio_01","spawn_bio_02","spawn_bio_03","spawn_bio_04","spawn_bio_05","spawn_bio_07","spawn_bio_08","spawn_parasite"};
            for (int i=0;i<names.length;i++) addAction(x1+(i%2)*250,y+(i/2)*29,238,bh,names[i],ids[i]);
            addAction(x1,y+120,bw,bh,"СОЗДАТЬ BIO ПО ПРОФИЛЮ ОБЪЕКТА","bio_profile_spawn");
        } else if (page == 2) {
            String[] names = {"КВОТА $1 500","КВОТА $3 000","КВОТА $5 000","КВОТА $8 000","КВОТА $12 000",
                    "+$1 000 К БАЛАНСУ","+$5 000 К БАЛАНСУ","УСТАНОВИТЬ БАЛАНС $10 000"};
            String[] ids = {"quota_1500","quota_3000","quota_5000","quota_8000","quota_12000",
                    "money_add_1000","money_add_5000","money_set_10000"};
            for (int i=0;i<names.length;i++) addAction(x1+(i%2)*250,y+(i/2)*29,238,bh,names[i],ids[i]);
        } else if (page == 3) {
            String[] names = {"ОБРАЗЕЦ: ТКАНЬ","ОБРАЗЕЦ: КРОВЬ","ОБРАЗЕЦ: ПАРАЗИТ","ОБРАЗЕЦ: ОРГАН",
                    "ОБРАЗЕЦ: ИНФИЦИРОВАННОЕ ЯДРО","ОБРАЗЕЦ: ПЕРВИЧНАЯ КУЛЬТУРА","ОБРАЗЕЦ: РЕАКТОР"};
            String[] ids = {"sample_tissue","sample_blood","sample_parasite","sample_organ","sample_core","sample_culture","sample_reactor"};
            for (int i=0;i<names.length;i++) addAction(x1+(i%2)*250,y+(i/2)*29,238,bh,names[i],ids[i]);
            for (int i=1;i<=10;i++) {
                final int level=i;
                addDrawableChild(button(x1+((i-1)%5)*50,y+151+((i-1)/5)*28,46,"L"+i,()->action("difficulty_"+level)));
            }
        } else {
            String[] names = {"ФОНАРИК — $100","АПТЕЧКА — $250","ДАТЧИК ДВИЖЕНИЯ — $350","ЗАЩИТНАЯ МАСКА — $400",
                    "УСТРОЙСТВО ПОДАВЛЕНИЯ — $900","ШУМОВАЯ ПРИМАНКА — $300","УСИЛЕННЫЙ КОНТЕЙНЕР — $450",
                    "БИОСКАНЕР — $500","КАРТА ДОСТУПА I — $600","КАРТА ДОСТУПА II — $600","КАРТА ДОСТУПА III — $600"};
            String[] ids = {"buy_flashlight","buy_medkit","buy_motion_detector","buy_protective_mask","buy_suppression_device",
                    "buy_noise_lure","buy_reinforced_container","buy_field_scanner","buy_access_card_1","buy_access_card_2","buy_access_card_3"};
            for (int i=0;i<names.length;i++) addAction(x1+(i%2)*250,y+(i/2)*27,238,bh,names[i],ids[i]);
        }
        addDrawableChild(button(left + panelW - 94, top + 8, 80, "ЗАКРЫТЬ", () -> close()));
    }

    private ButtonWidget button(int x,int y,int w,String label,Runnable run) {
        return ButtonWidget.builder(Text.literal(label), b -> run.run()).dimensions(x,y,w,20).build();
    }
    private void addAction(int x,int y,int w,int h,String label,String id) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action(id)).dimensions(x,y,w,h).build());
    }

    @Override
    public void render(DrawContext c,int mouseX,int mouseY,float delta) {
        renderBackground(c);
        int panelW=Math.min(520,width-32), left=(width-panelW)/2, top=Math.max(28,(height-320)/2);
        c.fill(0,0,width,height,0x99101418);
        c.fill(left-2,top-2,left+panelW+2,top+322,Ui.BG);
        c.fill(left,top,left+panelW,top+320,BG);
        c.fill(left,top,left+panelW,top+3,AMBER);
        c.fill(left+1,top+31,left+panelW-1,top+32,LINE);
        c.drawText(textRenderer,"EIDOS  /  ОПЕРАТОРСКИЙ КОНТУР",left+14,top+12,WHITE,false);
        c.drawText(textRenderer,"CONTAINMENT PROTOCOL     //     ПАНЕЛЬ УПРАВЛЕНИЯ",left+14,top+23,MUTED,false);
        c.fill(left+12,top+70,left+panelW-12,top+71,LINE);
        String[] labels={"УПРАВЛЕНИЕ ЭКСПЕДИЦИЕЙ","РЕЕСТР БИООБЪЕКТОВ","ФИНАНСЫ И КВОТЫ","ТЕСТОВЫЕ ИНСТРУМЕНТЫ","АРСЕНАЛ И СНАРЯЖЕНИЕ"};
        c.drawText(textRenderer,labels[page],left+14,top+78,AMBER,false);
        c.fill(left+12,top+100,left+panelW-12,top+101,LINE);
        c.drawText(textRenderer,"ДОСТУП: ОПЕРАТОР     /     SERVER AUTHORITY",left+14,top+300,MUTED,false);
        super.render(c,mouseX,mouseY,delta);
    }
    @Override public boolean shouldPause(){return false;}
}