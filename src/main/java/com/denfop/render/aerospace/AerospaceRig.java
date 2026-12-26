package com.denfop.render.aerospace;

final class AerospaceRig {
    record Arm(
            String key,
            char axis,
            double[] shoulder,
            double[] elbow,
            double[] tip,
            double a,
            double b,
            double[] wrist,
            double restYaw,
            double restPitch,
            double length) {}

    record Part(
            String key,
            double[] pivot,
            char axis,
            double angle,
            double start,
            double[] center,
            double[] half) {}

    record Product(double[] center, double scale, double height, Part[] parts) {}

    static Arm[] arms(String kind) {
        return switch (kind) {
            case "rocket" ->
                    new Arm[] {
                        new Arm(
                                "rocket/ruka1",
                                'x',
                                new double[] {0.050000, 0.606795, -0.144327},
                                new double[] {0.050000, 0.892136, -0.245092},
                                new double[] {0.046125, 1.284897, 0.232061},
                                4,
                                16,
                                new double[] {0.046125000, 1.284343750, 0.183912167},
                                0,
                                0.0,
                                0.165356168),
                        new Arm(
                                "rocket/ruka2",
                                'x',
                                new double[] {0.940000, 0.674490, 1.173556},
                                new double[] {0.940000, 0.969036, 1.277572},
                                new double[] {1.120081, 1.461395, 0.762600},
                                -4,
                                -24,
                                new double[] {0.940625000, 1.461395000, 0.849232153},
                                180,
                                0.0,
                                0.242613890),
                        new Arm(
                                "rocket/ruka3",
                                'x',
                                new double[] {0.950000, 0.606795, -0.144327},
                                new double[] {0.947500, 0.970703, -0.065215},
                                new double[] {0.947500, 1.056772, 0.138064},
                                12,
                                -4,
                                new double[] {0.947500000, 1.074858282, 0.084771794},
                                0,
                                0.0,
                                0.187660902),
                        new Arm(
                                "rocket/ruka4",
                                'x',
                                new double[] {0.046625, 0.604662, 1.137012},
                                new double[] {0.046625, 0.935658, 1.253899},
                                new double[] {0.046625, 1.461190, 0.836574},
                                -4,
                                -16,
                                new double[] {0.046625000, 1.516568661, 0.932241413},
                                180,
                                22.5,
                                0.406420105)
                    };
            case "satellite" ->
                    new Arm[] {
                        new Arm(
                                "satellite/ruka1",
                                'z',
                                new double[] {-0.184375, 0.731795, 0.493173},
                                new double[] {-0.241391, 0.917136, 0.493173},
                                new double[] {0.151388, 1.303647, 0.497048},
                                0,
                                -32,
                                new double[] {0.103238927, 1.303093750, 0.497048125},
                                90,
                                0.0,
                                0.165355706),
                        new Arm(
                                "satellite/ruka3",
                                'x',
                                new double[] {0.496875, 0.606795, -0.113077},
                                new double[] {0.494375, 0.946785, -0.091708},
                                new double[] {0.494375, 1.009897, 0.044314},
                                24,
                                -20,
                                new double[] {0.494375000, 1.027983282, -0.008978206},
                                0,
                                0.0,
                                0.187660902),
                        new Arm(
                                "satellite/ruka4",
                                'z',
                                new double[] {1.124232, 0.598696, 0.491011},
                                new double[] {1.220080, 0.870112, 0.491011},
                                new double[] {0.877873, 1.301048, 0.491011},
                                0,
                                32,
                                new double[] {0.956320875, 1.346458594, 0.491010938},
                                -90,
                                22.5,
                                0.333624500)
                    };
            case "probe" ->
                    new Arm[] {
                        new Arm(
                                "probe/ruka3",
                                'x',
                                new double[] {0.496875, 0.606795, -0.113077},
                                new double[] {0.494375, 0.946785, -0.091708},
                                new double[] {0.494375, 1.009897, 0.044314},
                                24,
                                -20,
                                new double[] {0.494375000, 1.027983282, -0.008978206},
                                0,
                                0.0,
                                0.187660902),
                        new Arm(
                                "probe/ruka4",
                                'x',
                                new double[] {0.493230, 0.602124, 1.112231},
                                new double[] {0.493230, 0.830114, 1.192744},
                                new double[] {0.493230, 1.192101, 0.905290},
                                -16,
                                -16,
                                new double[] {0.493230312, 1.230245247, 0.971185423},
                                180,
                                22.5,
                                0.280564500)
                    };
            default -> new Arm[0];
        };
    }

    static Product product(String name) {
        return switch (name) {
            case "rocket" ->
                    new Product(
                            new double[] {0.500000, 0.955146, 0.500000},
                            0.188423,
                            20 / 16.0,
                            new Part[] {
                                new Part(
                                        "payload/rocket/stage0",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.1,
                                        new double[] {0.500000, 0.189097, 0.500000},
                                        new double[] {0.595891, 0.278805, 0.595891}),
                                new Part(
                                        "payload/rocket/stage1",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.28,
                                        new double[] {0.500000, 0.359375, 0.500000},
                                        new double[] {0.250000, 0.203125, 0.375000}),
                                new Part(
                                        "payload/rocket/stage2",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.5,
                                        new double[] {0.500000, 0.812500, 0.500000},
                                        new double[] {0.375000, 0.562500, 0.312500}),
                                new Part(
                                        "payload/rocket/stage3",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.7,
                                        new double[] {0.500000, 1.687500, 0.500000},
                                        new double[] {0.187500, 0.312500, 0.187500})
                            });
            case "adv_rocket" ->
                    new Product(
                            new double[] {0.500000, 0.943585, 0.500000},
                            0.165654,
                            20 / 16.0,
                            new Part[] {
                                new Part(
                                        "payload/adv_rocket/stage0",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.1,
                                        new double[] {0.500000, 0.263676, 0.500000},
                                        new double[] {0.668866, 0.376505, 0.668866}),
                                new Part(
                                        "payload/adv_rocket/stage1",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.28,
                                        new double[] {0.485172, 0.352919, 0.485172},
                                        new double[] {0.585959, 0.287262, 0.585959}),
                                new Part(
                                        "payload/adv_rocket/stage2",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.5,
                                        new double[] {0.500000, 1.031250, 0.500000},
                                        new double[] {0.697737, 0.718750, 0.697737}),
                                new Part(
                                        "payload/adv_rocket/stage3",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.7,
                                        new double[] {0.500000, 1.470328, 0.500000},
                                        new double[] {0.600787, 0.529672, 0.600787})
                            });
            case "imp_rocket" ->
                    new Product(
                            new double[] {0.496875, 0.939041, 0.507236},
                            0.233496,
                            20 / 16.0,
                            new Part[] {
                                new Part(
                                        "payload/imp_rocket/stage0",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.1,
                                        new double[] {0.496875, 0.363928, 0.507236},
                                        new double[] {0.576095, 0.361733, 0.566412}),
                                new Part(
                                        "payload/imp_rocket/stage1",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.28,
                                        new double[] {0.496875, 1.026687, 0.507236},
                                        new double[] {0.383883, 0.452552, 0.374200}),
                                new Part(
                                        "payload/imp_rocket/stage2",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.5,
                                        new double[] {0.500000, 1.598019, 0.500000},
                                        new double[] {0.270037, 0.224104, 0.268813}),
                                new Part(
                                        "payload/imp_rocket/stage3",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.7,
                                        new double[] {0.510302, 1.743127, 0.498775},
                                        new double[] {0.120772, 0.132758, 0.110469})
                            });
            case "per_rocket" ->
                    new Product(
                            new double[] {0.500000, 0.945833, 0.395262},
                            0.207884,
                            20 / 16.0,
                            new Part[] {
                                new Part(
                                        "payload/per_rocket/stage0",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.1,
                                        new double[] {0.500000, 0.255571, 0.373164},
                                        new double[] {0.570580, 0.362008, 0.571582}),
                                new Part(
                                        "payload/per_rocket/stage1",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.28,
                                        new double[] {0.500000, 0.852223, 0.426512},
                                        new double[] {0.614774, 0.876160, 0.562429}),
                                new Part(
                                        "payload/per_rocket/stage2",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.5,
                                        new double[] {0.500000, 1.809153, 0.531250},
                                        new double[] {0.371126, 0.152391, 0.339043}),
                                new Part(
                                        "payload/per_rocket/stage3",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.7,
                                        new double[] {0.500000, 1.907827, 0.537423},
                                        new double[] {0.262619, 0.090276, 0.238375})
                            });
            case "satellite" ->
                    new Product(
                            new double[] {0.500000, 0.373795, 0.424025},
                            0.133112,
                            0.825,
                            new Part[] {
                                new Part(
                                        "payload/satellite/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 0.373795, 0.345900},
                                        new double[] {0.281707, 0.301027, 0.591600}),
                                new Part(
                                        "payload/satellite/dish0",
                                        new double[] {0.500000, 0.375000, 0.937500},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 0.375000, 1.009417},
                                        new double[] {0.202099, 0.202099, 0.071917}),
                                new Part(
                                        "payload/satellite/panel0",
                                        new double[] {0.375000, 0.375000, 0.500000},
                                        'z',
                                        -45,
                                        0.48,
                                        new double[] {0.109375, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750}),
                                new Part(
                                        "payload/satellite/panel1",
                                        new double[] {0.625000, 0.375000, 0.500000},
                                        'z',
                                        45,
                                        0.55,
                                        new double[] {0.890625, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750})
                            });
            case "adv_satellite" ->
                    new Product(
                            new double[] {0.500000, 0.373795, 0.424025},
                            0.133112,
                            0.825,
                            new Part[] {
                                new Part(
                                        "payload/adv_satellite/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 0.373795, 0.345900},
                                        new double[] {0.281707, 0.301027, 0.591600}),
                                new Part(
                                        "payload/adv_satellite/dish0",
                                        new double[] {0.500000, 0.375000, 0.937500},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 0.375000, 1.009417},
                                        new double[] {0.202099, 0.202099, 0.071917}),
                                new Part(
                                        "payload/adv_satellite/panel0",
                                        new double[] {0.375000, 0.375000, 0.500000},
                                        'z',
                                        -45,
                                        0.48,
                                        new double[] {0.109375, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750}),
                                new Part(
                                        "payload/adv_satellite/panel1",
                                        new double[] {0.625000, 0.375000, 0.500000},
                                        'z',
                                        45,
                                        0.55,
                                        new double[] {0.890625, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750})
                            });
            case "imp_satellite" ->
                    new Product(
                            new double[] {0.500000, 0.373795, 0.424025},
                            0.133112,
                            0.825,
                            new Part[] {
                                new Part(
                                        "payload/imp_satellite/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 0.373795, 0.345900},
                                        new double[] {0.281707, 0.301027, 0.591600}),
                                new Part(
                                        "payload/imp_satellite/dish0",
                                        new double[] {0.500000, 0.375000, 0.937500},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 0.375000, 1.009417},
                                        new double[] {0.202099, 0.202099, 0.071917}),
                                new Part(
                                        "payload/imp_satellite/panel0",
                                        new double[] {0.375000, 0.375000, 0.500000},
                                        'z',
                                        -45,
                                        0.48,
                                        new double[] {0.109375, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750}),
                                new Part(
                                        "payload/imp_satellite/panel1",
                                        new double[] {0.625000, 0.375000, 0.500000},
                                        'z',
                                        45,
                                        0.55,
                                        new double[] {0.890625, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750})
                            });
            case "per_satellite" ->
                    new Product(
                            new double[] {0.500000, 0.373795, 0.424025},
                            0.133112,
                            0.825,
                            new Part[] {
                                new Part(
                                        "payload/per_satellite/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 0.373795, 0.345900},
                                        new double[] {0.281707, 0.301027, 0.591600}),
                                new Part(
                                        "payload/per_satellite/dish0",
                                        new double[] {0.500000, 0.375000, 0.937500},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 0.375000, 1.009417},
                                        new double[] {0.202099, 0.202099, 0.071917}),
                                new Part(
                                        "payload/per_satellite/panel0",
                                        new double[] {0.375000, 0.375000, 0.500000},
                                        'z',
                                        -45,
                                        0.48,
                                        new double[] {0.109375, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750}),
                                new Part(
                                        "payload/per_satellite/panel1",
                                        new double[] {0.625000, 0.375000, 0.500000},
                                        'z',
                                        45,
                                        0.55,
                                        new double[] {0.890625, 0.375000, 0.500000},
                                        new double[] {0.265625, 0.046875, 0.593750})
                            });
            case "probe" ->
                    new Product(
                            new double[] {0.500000, 1.007812, 0.500000},
                            0.120000,
                            0.8125,
                            new Part[] {
                                new Part(
                                        "payload/probe/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 1.007812, 0.500000},
                                        new double[] {0.406250, 0.695312, 0.312630}),
                                new Part(
                                        "payload/probe/dish0",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 1.590625, 0.500000},
                                        new double[] {0.187578, 0.006250, 0.187578}),
                                new Part(
                                        "payload/probe/dish1",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.37,
                                        new double[] {0.500000, 1.642578, 0.500000},
                                        new double[] {0.234473, 0.009766, 0.234473}),
                                new Part(
                                        "payload/probe/dish2",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.44,
                                        new double[] {0.500000, 1.686699, 0.500000},
                                        new double[] {0.316538, 0.008965, 0.316538}),
                                new Part(
                                        "payload/probe/panel0",
                                        new double[] {0.218750, 0.925000, 0.500000},
                                        'z',
                                        -30,
                                        0.48,
                                        new double[] {0.086871, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000}),
                                new Part(
                                        "payload/probe/panel1",
                                        new double[] {0.781250, 0.925000, 0.500000},
                                        'z',
                                        30,
                                        0.55,
                                        new double[] {0.913129, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000})
                            });
            case "adv_probe" ->
                    new Product(
                            new double[] {0.500000, 1.007812, 0.500000},
                            0.120000,
                            0.8125,
                            new Part[] {
                                new Part(
                                        "payload/adv_probe/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 1.007812, 0.500000},
                                        new double[] {0.406250, 0.695312, 0.312630}),
                                new Part(
                                        "payload/adv_probe/dish0",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 1.590625, 0.500000},
                                        new double[] {0.187578, 0.006250, 0.187578}),
                                new Part(
                                        "payload/adv_probe/dish1",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.37,
                                        new double[] {0.500000, 1.642578, 0.500000},
                                        new double[] {0.234473, 0.009766, 0.234473}),
                                new Part(
                                        "payload/adv_probe/dish2",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.44,
                                        new double[] {0.500000, 1.686699, 0.500000},
                                        new double[] {0.316538, 0.008965, 0.316538}),
                                new Part(
                                        "payload/adv_probe/panel0",
                                        new double[] {0.218750, 0.925000, 0.500000},
                                        'z',
                                        -30,
                                        0.48,
                                        new double[] {0.086871, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000}),
                                new Part(
                                        "payload/adv_probe/panel1",
                                        new double[] {0.781250, 0.925000, 0.500000},
                                        'z',
                                        30,
                                        0.55,
                                        new double[] {0.913129, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000})
                            });
            case "imp_probe" ->
                    new Product(
                            new double[] {0.500000, 1.007812, 0.500000},
                            0.120000,
                            0.8125,
                            new Part[] {
                                new Part(
                                        "payload/imp_probe/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 1.007812, 0.500000},
                                        new double[] {0.406250, 0.695312, 0.312630}),
                                new Part(
                                        "payload/imp_probe/dish0",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 1.590625, 0.500000},
                                        new double[] {0.187578, 0.006250, 0.187578}),
                                new Part(
                                        "payload/imp_probe/dish1",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.37,
                                        new double[] {0.500000, 1.642578, 0.500000},
                                        new double[] {0.234473, 0.009766, 0.234473}),
                                new Part(
                                        "payload/imp_probe/dish2",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.44,
                                        new double[] {0.500000, 1.686699, 0.500000},
                                        new double[] {0.316538, 0.008965, 0.316538}),
                                new Part(
                                        "payload/imp_probe/panel0",
                                        new double[] {0.218750, 0.925000, 0.500000},
                                        'z',
                                        -30,
                                        0.48,
                                        new double[] {0.086871, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000}),
                                new Part(
                                        "payload/imp_probe/panel1",
                                        new double[] {0.781250, 0.925000, 0.500000},
                                        'z',
                                        30,
                                        0.55,
                                        new double[] {0.913129, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000})
                            });
            case "per_probe" ->
                    new Product(
                            new double[] {0.500000, 1.007812, 0.500000},
                            0.120000,
                            0.8125,
                            new Part[] {
                                new Part(
                                        "payload/per_probe/body",
                                        new double[] {0.000000, 0.000000, 0.000000},
                                        'y',
                                        0,
                                        0.08,
                                        new double[] {0.500000, 1.007812, 0.500000},
                                        new double[] {0.406250, 0.695312, 0.312630}),
                                new Part(
                                        "payload/per_probe/dish0",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.3,
                                        new double[] {0.500000, 1.590625, 0.500000},
                                        new double[] {0.187578, 0.006250, 0.187578}),
                                new Part(
                                        "payload/per_probe/dish1",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.37,
                                        new double[] {0.500000, 1.642578, 0.500000},
                                        new double[] {0.234473, 0.009766, 0.234473}),
                                new Part(
                                        "payload/per_probe/dish2",
                                        new double[] {0.500000, 0.406250, 0.500000},
                                        'y',
                                        12,
                                        0.44,
                                        new double[] {0.500000, 1.686699, 0.500000},
                                        new double[] {0.316538, 0.008965, 0.316538}),
                                new Part(
                                        "payload/per_probe/panel0",
                                        new double[] {0.218750, 0.925000, 0.500000},
                                        'z',
                                        -30,
                                        0.48,
                                        new double[] {0.086871, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000}),
                                new Part(
                                        "payload/per_probe/panel1",
                                        new double[] {0.781250, 0.925000, 0.500000},
                                        'z',
                                        30,
                                        0.55,
                                        new double[] {0.913129, 0.923533, 0.503564},
                                        new double[] {0.024375, 0.487813, 0.195000})
                            });
            default -> null;
        };
    }

    static final String[] KEYS = {
        "rocket/ruka1_base",
        "rocket/ruka1_fore",
        "rocket/ruka1_head",
        "rocket/ruka2_base",
        "rocket/ruka2_fore",
        "rocket/ruka2_head",
        "rocket/ruka3_base",
        "rocket/ruka3_fore",
        "rocket/ruka3_head",
        "rocket/ruka4_base",
        "rocket/ruka4_fore",
        "rocket/ruka4_head",
        "payload/rocket/stage0",
        "payload/rocket/stage1",
        "payload/rocket/stage2",
        "payload/rocket/stage3",
        "payload/adv_rocket/stage0",
        "payload/adv_rocket/stage1",
        "payload/adv_rocket/stage2",
        "payload/adv_rocket/stage3",
        "payload/imp_rocket/stage0",
        "payload/imp_rocket/stage0_lod",
        "payload/imp_rocket/stage1",
        "payload/imp_rocket/stage1_lod",
        "payload/imp_rocket/stage2",
        "payload/imp_rocket/stage2_lod",
        "payload/imp_rocket/stage3",
        "payload/imp_rocket/stage3_lod",
        "payload/per_rocket/stage0",
        "payload/per_rocket/stage0_lod",
        "payload/per_rocket/stage1",
        "payload/per_rocket/stage1_lod",
        "payload/per_rocket/stage2",
        "payload/per_rocket/stage2_lod",
        "payload/per_rocket/stage3",
        "payload/per_rocket/stage3_lod",
        "satellite/ruka1_base",
        "satellite/ruka1_fore",
        "satellite/ruka1_head",
        "satellite/ruka3_base",
        "satellite/ruka3_fore",
        "satellite/ruka3_head",
        "satellite/ruka4_base",
        "satellite/ruka4_fore",
        "satellite/ruka4_head",
        "payload/satellite/body",
        "payload/satellite/dish0",
        "payload/satellite/panel0",
        "payload/satellite/panel1",
        "payload/adv_satellite/body",
        "payload/adv_satellite/dish0",
        "payload/adv_satellite/panel0",
        "payload/adv_satellite/panel1",
        "payload/imp_satellite/body",
        "payload/imp_satellite/dish0",
        "payload/imp_satellite/panel0",
        "payload/imp_satellite/panel1",
        "payload/per_satellite/body",
        "payload/per_satellite/dish0",
        "payload/per_satellite/panel0",
        "payload/per_satellite/panel1",
        "probe/ruka3_base",
        "probe/ruka3_fore",
        "probe/ruka3_head",
        "probe/ruka4_base",
        "probe/ruka4_fore",
        "probe/ruka4_head",
        "payload/probe/body",
        "payload/probe/dish0",
        "payload/probe/dish1",
        "payload/probe/dish2",
        "payload/probe/panel0",
        "payload/probe/panel1",
        "payload/adv_probe/body",
        "payload/adv_probe/dish0",
        "payload/adv_probe/dish1",
        "payload/adv_probe/dish2",
        "payload/adv_probe/panel0",
        "payload/adv_probe/panel1",
        "payload/imp_probe/body",
        "payload/imp_probe/dish0",
        "payload/imp_probe/dish1",
        "payload/imp_probe/dish2",
        "payload/imp_probe/panel0",
        "payload/imp_probe/panel1",
        "payload/per_probe/body",
        "payload/per_probe/dish0",
        "payload/per_probe/dish1",
        "payload/per_probe/dish2",
        "payload/per_probe/panel0",
        "payload/per_probe/panel1"
    };
}
