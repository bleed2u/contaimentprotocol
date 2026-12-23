package ru.containmentprotocol.facility;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import ru.containmentprotocol.data.ProtocolState;
import ru.containmentprotocol.expedition.FacilityProfile;

public class FacilityGameTest implements FabricGameTest {
    @GameTest(templateName=EMPTY_STRUCTURE,tickLimit=250000)
    public void generatedRaids(TestContext context) {
        generate(context,0);
    }

    private void generate(TestContext context,int index) {
        var server=context.getWorld().getServer();
        var state=ProtocolState.get(server);
        var run=FacilityRun.get(server);
        run.testWorld=context.getWorld();
        state.setFacilityProfile(FacilityProfile.values()[index]);
        context.assertTrue(run.start(server,42L+index,false),"Cannot start "+index);
        context.runAtTick(context.getTick()+1,()->check(context,index));
    }

    private void check(TestContext context,int index) {
        var server=context.getWorld().getServer();
        var run=FacilityRun.get(server);
        if(run.busy()) {
            context.waitAndRun(2,()->check(context,index));
            return;
        }
        context.assertTrue(run.validate(context.getWorld()),"Validation failed "+index);
        ProtocolState.get(server).resetExpedition();
        if(index==3) context.complete();
        else context.waitAndRun(3,()->generate(context,index+1));
    }
}
