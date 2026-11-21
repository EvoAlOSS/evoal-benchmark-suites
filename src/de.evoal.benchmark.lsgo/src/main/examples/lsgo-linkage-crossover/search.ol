// Example (and regression of the integration tests): the evolutionary algorithm with 'linkage-crossover' on the generated problem of the
// CEC 2013 LSGO function f13, whose 20 building blocks (the subcomponents) overlap in 5 variables
// each. 'linkage-statistics' records how often recombination preserves every building block,
// 'best-candidate-so-far' the best value. The chromosome lists the 905 features of the problem.
import "definitions" from 'de.evoal.core.math';
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'de.evoal.benchmark.lsgo.f13';

import "optimisation" from 'de.evoal.benchmark.lsgo.f13';

module 'search' {
    configure 'evolutionary-algorithm' for de.evoal.benchmark.lsgo.f13.'lsgo-f13' {
        'size-of-population' := 10;
        'number-of-offspring' := 10;
        'initialisation' := 'random-population' {};
        genotype := genotype {
            chromosomes := [
                'double-chromosome' {
                    features := [
                        data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4', data 'x:5', data 'x:6', data 'x:7', data 'x:8', data 'x:9',
                        data 'x:10', data 'x:11', data 'x:12', data 'x:13', data 'x:14', data 'x:15', data 'x:16', data 'x:17', data 'x:18', data 'x:19',
                        data 'x:20', data 'x:21', data 'x:22', data 'x:23', data 'x:24', data 'x:25', data 'x:26', data 'x:27', data 'x:28', data 'x:29',
                        data 'x:30', data 'x:31', data 'x:32', data 'x:33', data 'x:34', data 'x:35', data 'x:36', data 'x:37', data 'x:38', data 'x:39',
                        data 'x:40', data 'x:41', data 'x:42', data 'x:43', data 'x:44', data 'x:45', data 'x:46', data 'x:47', data 'x:48', data 'x:49',
                        data 'x:50', data 'x:51', data 'x:52', data 'x:53', data 'x:54', data 'x:55', data 'x:56', data 'x:57', data 'x:58', data 'x:59',
                        data 'x:60', data 'x:61', data 'x:62', data 'x:63', data 'x:64', data 'x:65', data 'x:66', data 'x:67', data 'x:68', data 'x:69',
                        data 'x:70', data 'x:71', data 'x:72', data 'x:73', data 'x:74', data 'x:75', data 'x:76', data 'x:77', data 'x:78', data 'x:79',
                        data 'x:80', data 'x:81', data 'x:82', data 'x:83', data 'x:84', data 'x:85', data 'x:86', data 'x:87', data 'x:88', data 'x:89',
                        data 'x:90', data 'x:91', data 'x:92', data 'x:93', data 'x:94', data 'x:95', data 'x:96', data 'x:97', data 'x:98', data 'x:99',
                        data 'x:100', data 'x:101', data 'x:102', data 'x:103', data 'x:104', data 'x:105', data 'x:106', data 'x:107', data 'x:108', data 'x:109',
                        data 'x:110', data 'x:111', data 'x:112', data 'x:113', data 'x:114', data 'x:115', data 'x:116', data 'x:117', data 'x:118', data 'x:119',
                        data 'x:120', data 'x:121', data 'x:122', data 'x:123', data 'x:124', data 'x:125', data 'x:126', data 'x:127', data 'x:128', data 'x:129',
                        data 'x:130', data 'x:131', data 'x:132', data 'x:133', data 'x:134', data 'x:135', data 'x:136', data 'x:137', data 'x:138', data 'x:139',
                        data 'x:140', data 'x:141', data 'x:142', data 'x:143', data 'x:144', data 'x:145', data 'x:146', data 'x:147', data 'x:148', data 'x:149',
                        data 'x:150', data 'x:151', data 'x:152', data 'x:153', data 'x:154', data 'x:155', data 'x:156', data 'x:157', data 'x:158', data 'x:159',
                        data 'x:160', data 'x:161', data 'x:162', data 'x:163', data 'x:164', data 'x:165', data 'x:166', data 'x:167', data 'x:168', data 'x:169',
                        data 'x:170', data 'x:171', data 'x:172', data 'x:173', data 'x:174', data 'x:175', data 'x:176', data 'x:177', data 'x:178', data 'x:179',
                        data 'x:180', data 'x:181', data 'x:182', data 'x:183', data 'x:184', data 'x:185', data 'x:186', data 'x:187', data 'x:188', data 'x:189',
                        data 'x:190', data 'x:191', data 'x:192', data 'x:193', data 'x:194', data 'x:195', data 'x:196', data 'x:197', data 'x:198', data 'x:199',
                        data 'x:200', data 'x:201', data 'x:202', data 'x:203', data 'x:204', data 'x:205', data 'x:206', data 'x:207', data 'x:208', data 'x:209',
                        data 'x:210', data 'x:211', data 'x:212', data 'x:213', data 'x:214', data 'x:215', data 'x:216', data 'x:217', data 'x:218', data 'x:219',
                        data 'x:220', data 'x:221', data 'x:222', data 'x:223', data 'x:224', data 'x:225', data 'x:226', data 'x:227', data 'x:228', data 'x:229',
                        data 'x:230', data 'x:231', data 'x:232', data 'x:233', data 'x:234', data 'x:235', data 'x:236', data 'x:237', data 'x:238', data 'x:239',
                        data 'x:240', data 'x:241', data 'x:242', data 'x:243', data 'x:244', data 'x:245', data 'x:246', data 'x:247', data 'x:248', data 'x:249',
                        data 'x:250', data 'x:251', data 'x:252', data 'x:253', data 'x:254', data 'x:255', data 'x:256', data 'x:257', data 'x:258', data 'x:259',
                        data 'x:260', data 'x:261', data 'x:262', data 'x:263', data 'x:264', data 'x:265', data 'x:266', data 'x:267', data 'x:268', data 'x:269',
                        data 'x:270', data 'x:271', data 'x:272', data 'x:273', data 'x:274', data 'x:275', data 'x:276', data 'x:277', data 'x:278', data 'x:279',
                        data 'x:280', data 'x:281', data 'x:282', data 'x:283', data 'x:284', data 'x:285', data 'x:286', data 'x:287', data 'x:288', data 'x:289',
                        data 'x:290', data 'x:291', data 'x:292', data 'x:293', data 'x:294', data 'x:295', data 'x:296', data 'x:297', data 'x:298', data 'x:299',
                        data 'x:300', data 'x:301', data 'x:302', data 'x:303', data 'x:304', data 'x:305', data 'x:306', data 'x:307', data 'x:308', data 'x:309',
                        data 'x:310', data 'x:311', data 'x:312', data 'x:313', data 'x:314', data 'x:315', data 'x:316', data 'x:317', data 'x:318', data 'x:319',
                        data 'x:320', data 'x:321', data 'x:322', data 'x:323', data 'x:324', data 'x:325', data 'x:326', data 'x:327', data 'x:328', data 'x:329',
                        data 'x:330', data 'x:331', data 'x:332', data 'x:333', data 'x:334', data 'x:335', data 'x:336', data 'x:337', data 'x:338', data 'x:339',
                        data 'x:340', data 'x:341', data 'x:342', data 'x:343', data 'x:344', data 'x:345', data 'x:346', data 'x:347', data 'x:348', data 'x:349',
                        data 'x:350', data 'x:351', data 'x:352', data 'x:353', data 'x:354', data 'x:355', data 'x:356', data 'x:357', data 'x:358', data 'x:359',
                        data 'x:360', data 'x:361', data 'x:362', data 'x:363', data 'x:364', data 'x:365', data 'x:366', data 'x:367', data 'x:368', data 'x:369',
                        data 'x:370', data 'x:371', data 'x:372', data 'x:373', data 'x:374', data 'x:375', data 'x:376', data 'x:377', data 'x:378', data 'x:379',
                        data 'x:380', data 'x:381', data 'x:382', data 'x:383', data 'x:384', data 'x:385', data 'x:386', data 'x:387', data 'x:388', data 'x:389',
                        data 'x:390', data 'x:391', data 'x:392', data 'x:393', data 'x:394', data 'x:395', data 'x:396', data 'x:397', data 'x:398', data 'x:399',
                        data 'x:400', data 'x:401', data 'x:402', data 'x:403', data 'x:404', data 'x:405', data 'x:406', data 'x:407', data 'x:408', data 'x:409',
                        data 'x:410', data 'x:411', data 'x:412', data 'x:413', data 'x:414', data 'x:415', data 'x:416', data 'x:417', data 'x:418', data 'x:419',
                        data 'x:420', data 'x:421', data 'x:422', data 'x:423', data 'x:424', data 'x:425', data 'x:426', data 'x:427', data 'x:428', data 'x:429',
                        data 'x:430', data 'x:431', data 'x:432', data 'x:433', data 'x:434', data 'x:435', data 'x:436', data 'x:437', data 'x:438', data 'x:439',
                        data 'x:440', data 'x:441', data 'x:442', data 'x:443', data 'x:444', data 'x:445', data 'x:446', data 'x:447', data 'x:448', data 'x:449',
                        data 'x:450', data 'x:451', data 'x:452', data 'x:453', data 'x:454', data 'x:455', data 'x:456', data 'x:457', data 'x:458', data 'x:459',
                        data 'x:460', data 'x:461', data 'x:462', data 'x:463', data 'x:464', data 'x:465', data 'x:466', data 'x:467', data 'x:468', data 'x:469',
                        data 'x:470', data 'x:471', data 'x:472', data 'x:473', data 'x:474', data 'x:475', data 'x:476', data 'x:477', data 'x:478', data 'x:479',
                        data 'x:480', data 'x:481', data 'x:482', data 'x:483', data 'x:484', data 'x:485', data 'x:486', data 'x:487', data 'x:488', data 'x:489',
                        data 'x:490', data 'x:491', data 'x:492', data 'x:493', data 'x:494', data 'x:495', data 'x:496', data 'x:497', data 'x:498', data 'x:499',
                        data 'x:500', data 'x:501', data 'x:502', data 'x:503', data 'x:504', data 'x:505', data 'x:506', data 'x:507', data 'x:508', data 'x:509',
                        data 'x:510', data 'x:511', data 'x:512', data 'x:513', data 'x:514', data 'x:515', data 'x:516', data 'x:517', data 'x:518', data 'x:519',
                        data 'x:520', data 'x:521', data 'x:522', data 'x:523', data 'x:524', data 'x:525', data 'x:526', data 'x:527', data 'x:528', data 'x:529',
                        data 'x:530', data 'x:531', data 'x:532', data 'x:533', data 'x:534', data 'x:535', data 'x:536', data 'x:537', data 'x:538', data 'x:539',
                        data 'x:540', data 'x:541', data 'x:542', data 'x:543', data 'x:544', data 'x:545', data 'x:546', data 'x:547', data 'x:548', data 'x:549',
                        data 'x:550', data 'x:551', data 'x:552', data 'x:553', data 'x:554', data 'x:555', data 'x:556', data 'x:557', data 'x:558', data 'x:559',
                        data 'x:560', data 'x:561', data 'x:562', data 'x:563', data 'x:564', data 'x:565', data 'x:566', data 'x:567', data 'x:568', data 'x:569',
                        data 'x:570', data 'x:571', data 'x:572', data 'x:573', data 'x:574', data 'x:575', data 'x:576', data 'x:577', data 'x:578', data 'x:579',
                        data 'x:580', data 'x:581', data 'x:582', data 'x:583', data 'x:584', data 'x:585', data 'x:586', data 'x:587', data 'x:588', data 'x:589',
                        data 'x:590', data 'x:591', data 'x:592', data 'x:593', data 'x:594', data 'x:595', data 'x:596', data 'x:597', data 'x:598', data 'x:599',
                        data 'x:600', data 'x:601', data 'x:602', data 'x:603', data 'x:604', data 'x:605', data 'x:606', data 'x:607', data 'x:608', data 'x:609',
                        data 'x:610', data 'x:611', data 'x:612', data 'x:613', data 'x:614', data 'x:615', data 'x:616', data 'x:617', data 'x:618', data 'x:619',
                        data 'x:620', data 'x:621', data 'x:622', data 'x:623', data 'x:624', data 'x:625', data 'x:626', data 'x:627', data 'x:628', data 'x:629',
                        data 'x:630', data 'x:631', data 'x:632', data 'x:633', data 'x:634', data 'x:635', data 'x:636', data 'x:637', data 'x:638', data 'x:639',
                        data 'x:640', data 'x:641', data 'x:642', data 'x:643', data 'x:644', data 'x:645', data 'x:646', data 'x:647', data 'x:648', data 'x:649',
                        data 'x:650', data 'x:651', data 'x:652', data 'x:653', data 'x:654', data 'x:655', data 'x:656', data 'x:657', data 'x:658', data 'x:659',
                        data 'x:660', data 'x:661', data 'x:662', data 'x:663', data 'x:664', data 'x:665', data 'x:666', data 'x:667', data 'x:668', data 'x:669',
                        data 'x:670', data 'x:671', data 'x:672', data 'x:673', data 'x:674', data 'x:675', data 'x:676', data 'x:677', data 'x:678', data 'x:679',
                        data 'x:680', data 'x:681', data 'x:682', data 'x:683', data 'x:684', data 'x:685', data 'x:686', data 'x:687', data 'x:688', data 'x:689',
                        data 'x:690', data 'x:691', data 'x:692', data 'x:693', data 'x:694', data 'x:695', data 'x:696', data 'x:697', data 'x:698', data 'x:699',
                        data 'x:700', data 'x:701', data 'x:702', data 'x:703', data 'x:704', data 'x:705', data 'x:706', data 'x:707', data 'x:708', data 'x:709',
                        data 'x:710', data 'x:711', data 'x:712', data 'x:713', data 'x:714', data 'x:715', data 'x:716', data 'x:717', data 'x:718', data 'x:719',
                        data 'x:720', data 'x:721', data 'x:722', data 'x:723', data 'x:724', data 'x:725', data 'x:726', data 'x:727', data 'x:728', data 'x:729',
                        data 'x:730', data 'x:731', data 'x:732', data 'x:733', data 'x:734', data 'x:735', data 'x:736', data 'x:737', data 'x:738', data 'x:739',
                        data 'x:740', data 'x:741', data 'x:742', data 'x:743', data 'x:744', data 'x:745', data 'x:746', data 'x:747', data 'x:748', data 'x:749',
                        data 'x:750', data 'x:751', data 'x:752', data 'x:753', data 'x:754', data 'x:755', data 'x:756', data 'x:757', data 'x:758', data 'x:759',
                        data 'x:760', data 'x:761', data 'x:762', data 'x:763', data 'x:764', data 'x:765', data 'x:766', data 'x:767', data 'x:768', data 'x:769',
                        data 'x:770', data 'x:771', data 'x:772', data 'x:773', data 'x:774', data 'x:775', data 'x:776', data 'x:777', data 'x:778', data 'x:779',
                        data 'x:780', data 'x:781', data 'x:782', data 'x:783', data 'x:784', data 'x:785', data 'x:786', data 'x:787', data 'x:788', data 'x:789',
                        data 'x:790', data 'x:791', data 'x:792', data 'x:793', data 'x:794', data 'x:795', data 'x:796', data 'x:797', data 'x:798', data 'x:799',
                        data 'x:800', data 'x:801', data 'x:802', data 'x:803', data 'x:804', data 'x:805', data 'x:806', data 'x:807', data 'x:808', data 'x:809',
                        data 'x:810', data 'x:811', data 'x:812', data 'x:813', data 'x:814', data 'x:815', data 'x:816', data 'x:817', data 'x:818', data 'x:819',
                        data 'x:820', data 'x:821', data 'x:822', data 'x:823', data 'x:824', data 'x:825', data 'x:826', data 'x:827', data 'x:828', data 'x:829',
                        data 'x:830', data 'x:831', data 'x:832', data 'x:833', data 'x:834', data 'x:835', data 'x:836', data 'x:837', data 'x:838', data 'x:839',
                        data 'x:840', data 'x:841', data 'x:842', data 'x:843', data 'x:844', data 'x:845', data 'x:846', data 'x:847', data 'x:848', data 'x:849',
                        data 'x:850', data 'x:851', data 'x:852', data 'x:853', data 'x:854', data 'x:855', data 'x:856', data 'x:857', data 'x:858', data 'x:859',
                        data 'x:860', data 'x:861', data 'x:862', data 'x:863', data 'x:864', data 'x:865', data 'x:866', data 'x:867', data 'x:868', data 'x:869',
                        data 'x:870', data 'x:871', data 'x:872', data 'x:873', data 'x:874', data 'x:875', data 'x:876', data 'x:877', data 'x:878', data 'x:879',
                        data 'x:880', data 'x:881', data 'x:882', data 'x:883', data 'x:884', data 'x:885', data 'x:886', data 'x:887', data 'x:888', data 'x:889',
                        data 'x:890', data 'x:891', data 'x:892', data 'x:893', data 'x:894', data 'x:895', data 'x:896', data 'x:897', data 'x:898', data 'x:899',
                        data 'x:900', data 'x:901', data 'x:902', data 'x:903', data 'x:904'
                    ];
                    recombination := [
                        'linkage-crossover' {
                            crossover := 'uniform-crossover' { probability := 0.9; 'swap-probability' := 0.5; };
                            'minimum-correlation' := 0.0;
                        }
                    ];
                    mutation := [ 'gaussian-mutation' { sigma := 10.0; 'gene-probability' := 0.01; } ];
                }
            ];
        };
        'parent-selection' := 'tournament-selection' { size := 2; };
        replacement := 'survivor-replacement' {
            selection := 'elite-selection' { count := 2; rest := 'tournament-selection' { size := 2; }; };
        };

        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 5; } ];

        document := ['best-candidate-so-far' { 'store-search-space' := false; }, 'linkage-statistics' {}];
    }
}
