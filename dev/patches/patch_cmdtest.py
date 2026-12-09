# -*- coding: utf-8 -*-
import io

p = r'D:\AI Agent\FILES\Program\particlepanel\src\main\java\com\particlepanel\dev\DevAutoTest.java'
s = io.open(p, encoding='utf-8').read()

if 'fwcmdtest' not in s:
    s = s.replace('''        if (MODE.equals("fwphys")) {
            fireworkPhysicsTest(client);
            return;
        }''', '''        if (MODE.equals("fwphys")) {
            fireworkPhysicsTest(client);
            return;
        }
        if (MODE.equals("fwcmdtest")) {
            particleCommandTest(client);
            return;
        }''')

    method = '''
    private static boolean cmdTestDone;

    /** Diagnostic: check which particle argument forms the ParticleEx command accepts. */
    private static void particleCommandTest(Minecraft client) {
        if (cmdTestDone || ticks < 60 || client.getSingleplayerServer() == null || client.player == null) {
            return;
        }
        cmdTestDone = true;
        var server = client.getSingleplayerServer();
        server.execute(() -> {
            var source = server.createCommandSourceStack().withSuppressedOutput();
            String[] commands = {
                    "particleex normal minecraft:flame 100 100 100 1 0.5 0.5 1 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \\"vx=x*0.1;vy=0.05;vz=z*0.1\\" 1.0 null",
                    "particleex normal minecraft:dust 100 100 100 1.0 0.2 0.2 1.0 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \\"vx=x*0.1;vy=0.05;vz=z*0.1\\" 1.0 null",
                    "particleex normal minecraft:dust{color:[1.0,0.2,0.2],scale:1.0} 100 100 100 1.0 0.2 0.2 1.0 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \\"vx=x*0.1;vy=0.05;vz=z*0.1\\" 1.0 null",
                    "particleex normal minecraft:end_rod 100 100 100 1 0.2 0.2 1 0.0 0.0 0.0 0.4 0.4 0.4 30 40 \\"vx=x*0.1;vy=0.05;vz=z*0.1\\" 1.0 null"
            };
            for (String command : commands) {
                try {
                    int result = server.getCommands().performPrefixedCommand(source, command);
                    log("cmd test [" + command.substring(0, Math.min(60, command.length())) + "] result=" + result);
                } catch (Exception e) {
                    log("cmd test exception: " + e.getMessage());
                }
            }
        });
    }

'''
    idx = s.rfind('}')
    s = s[:idx] + method + s[idx:]
    io.open(p, 'w', encoding='utf-8').write(s)
    print('cmd test added')
else:
    print('already')
