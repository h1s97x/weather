package com.zenkit.weather.domain.city

import com.zenkit.weather.domain.model.City

/**
 * 内置中国城市列表（含港澳台），离线可用，不依赖定位与在线搜索服务。
 * 坐标为城市中心近似值，精确到小数点后 4 位，足够 Open-Meteo 网格预报使用。
 */
object CityCatalog {

    val cities: List<City> = listOf(
        // 直辖市
        City("beijing", "北京", "北京市", "beijing", "bj", 39.9042, 116.4074),
        City("shanghai", "上海", "上海市", "shanghai", "sh", 31.2304, 121.4737),
        City("tianjin", "天津", "天津市", "tianjin", "tj", 39.0842, 117.2009),
        City("chongqing", "重庆", "重庆市", "chongqing", "cq", 29.5630, 106.5516),
        // 河北
        City("shijiazhuang", "石家庄", "河北省", "shijiazhuang", "sjz", 38.0428, 114.5149),
        City("tangshan", "唐山", "河北省", "tangshan", "ts", 39.6305, 118.1802),
        City("qinhuangdao", "秦皇岛", "河北省", "qinhuangdao", "qhd", 39.9354, 119.6005),
        City("baoding", "保定", "河北省", "baoding", "bd", 38.8740, 115.4646),
        City("handan", "邯郸", "河北省", "handan", "hd", 36.6253, 114.5391),
        City("langfang", "廊坊", "河北省", "langfang", "lf", 39.5379, 116.6836),
        // 山西
        City("taiyuan", "太原", "山西省", "taiyuan", "ty", 37.8706, 112.5489),
        City("datong", "大同", "山西省", "datong", "dt", 40.0768, 113.3001),
        // 内蒙古
        City("huhehaote", "呼和浩特", "内蒙古自治区", "huhehaote", "hhht", 40.8424, 111.7490),
        City("baotou", "包头", "内蒙古自治区", "baotou", "bt", 40.6574, 109.8403),
        City("eerduosi", "鄂尔多斯", "内蒙古自治区", "eerduosi", "eeds", 39.6086, 109.7813),
        // 辽宁
        City("shenyang", "沈阳", "辽宁省", "shenyang", "sy", 41.8057, 123.4315),
        City("dalian", "大连", "辽宁省", "dalian", "dl", 38.9140, 121.6147),
        City("anshan", "鞍山", "辽宁省", "anshan", "as", 41.1085, 122.9946),
        // 吉林
        City("changchun", "长春", "吉林省", "changchun", "cc", 43.8171, 125.3235),
        City("jilin", "吉林", "吉林省", "jilin", "jl", 43.8378, 126.5494),
        // 黑龙江
        City("haerbin", "哈尔滨", "黑龙江省", "haerbin", "heb", 45.8038, 126.5349),
        City("qiqihaer", "齐齐哈尔", "黑龙江省", "qiqihaer", "qqhe", 47.3543, 123.9180),
        City("daqing", "大庆", "黑龙江省", "daqing", "dq", 46.5893, 125.1038),
        // 江苏
        City("nanjing", "南京", "江苏省", "nanjing", "nj", 32.0603, 118.7969),
        City("suzhou", "苏州", "江苏省", "suzhou", "sz", 31.2989, 120.5853),
        City("wuxi", "无锡", "江苏省", "wuxi", "wx", 31.4912, 120.3119),
        City("changzhou", "常州", "江苏省", "changzhou", "cz", 31.8107, 119.9741),
        City("nantong", "南通", "江苏省", "nantong", "nt", 31.9802, 120.8943),
        City("xuzhou", "徐州", "江苏省", "xuzhou", "xz", 34.2044, 117.2858),
        City("yangzhou", "扬州", "江苏省", "yangzhou", "yz", 32.3942, 119.4129),
        // 浙江
        City("hangzhou", "杭州", "浙江省", "hangzhou", "hz", 30.2741, 120.1551),
        City("ningbo", "宁波", "浙江省", "ningbo", "nb", 29.8683, 121.5440),
        City("wenzhou", "温州", "浙江省", "wenzhou", "wz", 27.9938, 120.6994),
        City("jinhua", "金华", "浙江省", "jinhua", "jh", 29.0791, 119.6474),
        City("jiaxing", "嘉兴", "浙江省", "jiaxing", "jx", 30.7461, 120.7555),
        City("shaoxing", "绍兴", "浙江省", "shaoxing", "sx", 30.0303, 120.5802),
        // 安徽
        City("hefei", "合肥", "安徽省", "hefei", "hf", 31.8206, 117.2272),
        City("wuhu", "芜湖", "安徽省", "wuhu", "wh", 31.3526, 118.4331),
        City("huangshan", "黄山", "安徽省", "huangshan", "hs", 29.7147, 118.3375),
        // 福建
        City("fuzhou", "福州", "福建省", "fuzhou", "fz", 26.0745, 119.2965),
        City("xiamen", "厦门", "福建省", "xiamen", "xm", 24.4798, 118.0894),
        City("quanzhou", "泉州", "福建省", "quanzhou", "qz", 24.8741, 118.6757),
        // 江西
        City("nanchang", "南昌", "江西省", "nanchang", "nc", 28.6820, 115.8579),
        City("jiujiang", "九江", "江西省", "jiujiang", "jj", 29.7051, 116.0019),
        City("ganzhou", "赣州", "江西省", "ganzhou", "gz", 25.8311, 114.9350),
        // 山东
        City("jinan", "济南", "山东省", "jinan", "jn", 36.6512, 117.1201),
        City("qingdao", "青岛", "山东省", "qingdao", "qd", 36.0671, 120.3826),
        City("yantai", "烟台", "山东省", "yantai", "yt", 37.4638, 121.4479),
        City("weihai", "威海", "山东省", "weihai", "wh", 37.5128, 122.1204),
        City("weifang", "潍坊", "山东省", "weifang", "wf", 36.7069, 119.1618),
        City("linyi", "临沂", "山东省", "linyi", "ly", 35.1047, 118.3564),
        // 河南
        City("zhengzhou", "郑州", "河南省", "zhengzhou", "zz", 34.7466, 113.6254),
        City("luoyang", "洛阳", "河南省", "luoyang", "ly", 34.6197, 112.4540),
        City("kaifeng", "开封", "河南省", "kaifeng", "kf", 34.7972, 114.3075),
        // 湖北
        City("wuhan", "武汉", "湖北省", "wuhan", "wh", 30.5928, 114.3055),
        City("yichang", "宜昌", "湖北省", "yichang", "yc", 30.6919, 111.2865),
        City("xiangyang", "襄阳", "湖北省", "xiangyang", "xy", 32.0090, 112.1220),
        // 湖南
        City("changsha", "长沙", "湖南省", "changsha", "cs", 28.2282, 112.9388),
        City("zhuzhou", "株洲", "湖南省", "zhuzhou", "zz", 27.8274, 113.1340),
        City("zhangjiajie", "张家界", "湖南省", "zhangjiajie", "zjj", 29.1170, 110.4792),
        // 广东
        City("guangzhou", "广州", "广东省", "guangzhou", "gz", 23.1291, 113.2644),
        City("shenzhen", "深圳", "广东省", "shenzhen", "sz", 22.5431, 114.0579),
        City("zhuhai", "珠海", "广东省", "zhuhai", "zh", 22.2707, 113.5767),
        City("foshan", "佛山", "广东省", "foshan", "fs", 23.0215, 113.1214),
        City("dongguan", "东莞", "广东省", "dongguan", "dg", 23.0207, 113.7518),
        City("zhongshan", "中山", "广东省", "zhongshan", "zs", 22.5176, 113.3926),
        City("huizhou", "惠州", "广东省", "huizhou", "hz", 23.1115, 114.4161),
        City("shantou", "汕头", "广东省", "shantou", "st", 23.3541, 116.6819),
        City("zhanjiang", "湛江", "广东省", "zhanjiang", "zj", 21.2707, 110.3594),
        // 广西
        City("nanning", "南宁", "广西壮族自治区", "nanning", "nn", 22.8170, 108.3665),
        City("guilin", "桂林", "广西壮族自治区", "guilin", "gl", 25.2736, 110.2900),
        City("liuzhou", "柳州", "广西壮族自治区", "liuzhou", "lz", 24.3264, 109.4281),
        City("beihai", "北海", "广西壮族自治区", "beihai", "bh", 21.4811, 109.1202),
        // 海南
        City("haikou", "海口", "海南省", "haikou", "hk", 20.0440, 110.1999),
        City("sanya", "三亚", "海南省", "sanya", "sy", 18.2528, 109.5119),
        // 四川
        City("chengdu", "成都", "四川省", "chengdu", "cd", 30.5728, 104.0668),
        City("mianyang", "绵阳", "四川省", "mianyang", "my", 31.4675, 104.6796),
        City("leshan", "乐山", "四川省", "leshan", "ls", 29.5521, 103.7656),
        City("jiuzhaigou", "九寨沟", "四川省", "jiuzhaigou", "jzg", 33.2600, 103.9200),
        // 贵州
        City("guiyang", "贵阳", "贵州省", "guiyang", "gy", 26.6470, 106.6302),
        City("zunyi", "遵义", "贵州省", "zunyi", "zy", 27.7257, 106.9272),
        // 云南
        City("kunming", "昆明", "云南省", "kunming", "km", 25.0389, 102.7183),
        City("dali", "大理", "云南省", "dali", "dl", 25.6065, 100.2676),
        City("lijiang", "丽江", "云南省", "lijiang", "lj", 26.8550, 100.2278),
        City("xishuangbanna", "西双版纳", "云南省", "xishuangbanna", "xsbn", 22.0017, 100.7979),
        // 西藏
        City("lasa", "拉萨", "西藏自治区", "lasa", "ls", 29.6520, 91.1721),
        // 陕西
        City("xian", "西安", "陕西省", "xian", "xa", 34.3416, 108.9398),
        City("baoji", "宝鸡", "陕西省", "baoji", "bj", 34.3619, 107.2373),
        City("yanan", "延安", "陕西省", "yanan", "ya", 36.5853, 109.4898),
        // 甘肃
        City("lanzhou", "兰州", "甘肃省", "lanzhou", "lz", 36.0611, 103.8343),
        City("tianshui", "天水", "甘肃省", "tianshui", "ts", 34.5809, 105.7249),
        City("dunhuang", "敦煌", "甘肃省", "dunhuang", "dh", 40.1421, 94.6618),
        // 青海
        City("xining", "西宁", "青海省", "xining", "xn", 36.6171, 101.7782),
        // 宁夏
        City("yinchuan", "银川", "宁夏回族自治区", "yinchuan", "yc", 38.4872, 106.2309),
        // 新疆
        City("wulumuqi", "乌鲁木齐", "新疆维吾尔自治区", "wulumuqi", "wlmq", 43.8256, 87.6168),
        City("kashi", "喀什", "新疆维吾尔自治区", "kashi", "ks", 39.4704, 75.9898),
        City("yining", "伊宁", "新疆维吾尔自治区", "yining", "yn", 43.9169, 81.3241),
        City("tulufan", "吐鲁番", "新疆维吾尔自治区", "tulufan", "tlf", 42.9476, 89.1841),
        // 港澳台
        City("xianggang", "香港", "香港特别行政区", "xianggang", "xg", 22.3193, 114.1694),
        City("aomen", "澳门", "澳门特别行政区", "aomen", "am", 22.1987, 113.5439),
        City("taibei", "台北", "台湾省", "taibei", "tb", 25.0330, 121.5654),
        City("gaoxiong", "高雄", "台湾省", "gaoxiong", "gx", 22.6273, 120.3014),
    )

    private val byId: Map<String, City> = cities.associateBy { it.id }

    val validIds: Set<String> = byId.keys

    fun find(id: String): City? = byId[id]
}
