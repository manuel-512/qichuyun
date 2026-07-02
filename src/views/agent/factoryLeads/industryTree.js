export const industryTree = [
  {
    id: 'a-agriculture',
    code: 'A',
    name: '农、林、牧、渔业',
    children: [
      { id: 'a01-agriculture', code: '01', name: '农业', keywords: ['农业公司', '种植基地', '农产品加工', '现代农业园'] },
      { id: 'a02-forestry', code: '02', name: '林业', keywords: ['林业公司', '木材基地', '竹木加工', '林产品'] },
      { id: 'a03-animal', code: '03', name: '畜牧业', keywords: ['养殖基地', '畜牧公司', '饲料加工', '牧业公司'] },
      { id: 'a04-fishery', code: '04', name: '渔业', keywords: ['水产养殖', '渔业公司', '水产品加工', '冷链水产'] },
      { id: 'a05-support', code: '05', name: '农、林、牧、渔专业及辅助性活动', keywords: ['农业服务', '农机服务', '农产品仓储', '农资供应'] }
    ]
  },
  {
    id: 'b-mining',
    code: 'B',
    name: '采矿业',
    children: [
      { id: 'b06-coal', code: '06', name: '煤炭开采和洗选业', keywords: ['煤炭开采', '洗煤厂', '煤炭加工'] },
      { id: 'b07-oil-gas', code: '07', name: '石油和天然气开采业', keywords: ['石油天然气', '油气设备', '油田服务'] },
      { id: 'b08-ferrous', code: '08', name: '黑色金属矿采选业', keywords: ['铁矿', '黑色金属矿', '矿产品加工'] },
      { id: 'b09-nonferrous', code: '09', name: '有色金属矿采选业', keywords: ['有色金属矿', '铜矿', '铝矿'] },
      { id: 'b10-nonmetal', code: '10', name: '非金属矿采选业', keywords: ['非金属矿', '石材加工', '砂石骨料'] },
      { id: 'b11-support', code: '11', name: '开采专业及辅助性活动', keywords: ['矿山服务', '开采辅助', '矿山工程'] }
    ]
  },
  {
    id: 'c-manufacturing',
    code: 'C',
    name: '制造业',
    children: [
      { id: 'c13-agri-food', code: '13', name: '农副食品加工业', keywords: ['食品加工', '农产品加工', '粮油加工', '肉制品加工'] },
      { id: 'c14-food', code: '14', name: '食品制造业', keywords: ['食品制造', '烘焙食品', '方便食品', '调味品'] },
      { id: 'c15-drink-tea', code: '15', name: '酒、饮料和精制茶制造业', keywords: ['饮料厂', '酒业公司', '茶叶加工', '瓶装水'] },
      { id: 'c17-textile', code: '17', name: '纺织业', keywords: ['纺织厂', '面料加工', '针织', '织造'] },
      { id: 'c18-apparel', code: '18', name: '纺织服装、服饰业', keywords: ['服装厂', '服饰加工', '制衣厂', '鞋服仓储'] },
      { id: 'c20-wood', code: '20', name: '木材加工和木、竹、藤、棕、草制品业', keywords: ['木材加工', '竹木制品', '木制品', '板材加工'] },
      { id: 'c21-furniture', code: '21', name: '家具制造业', keywords: ['家具制造', '家具厂', '办公家具', '智能家居'] },
      { id: 'c22-paper', code: '22', name: '造纸和纸制品业', keywords: ['纸制品', '包装纸箱', '纸箱厂', '纸品加工'] },
      { id: 'c23-printing', code: '23', name: '印刷和记录媒介复制业', keywords: ['印刷厂', '包装印刷', '标签印刷', '彩印'] },
      { id: 'c26-chemical', code: '26', name: '化学原料和化学制品制造业', keywords: ['化工材料', '涂料', '胶粘剂', '精细化工'] },
      { id: 'c27-pharma', code: '27', name: '医药制造业', keywords: ['医药制造', '生物医药', '医疗耗材', '制药厂'] },
      { id: 'c29-rubber-plastic', code: '29', name: '橡胶和塑料制品业', keywords: ['塑料制品', '橡胶制品', '注塑', '包装材料'] },
      { id: 'c30-nonmetal-products', code: '30', name: '非金属矿物制品业', keywords: ['建材', '玻璃制品', '陶瓷制品', '水泥制品'] },
      { id: 'c31-ferrous-smelt', code: '31', name: '黑色金属冶炼和压延加工业', keywords: ['钢材加工', '金属冶炼', '钢铁制品'] },
      { id: 'c32-nonferrous-smelt', code: '32', name: '有色金属冶炼和压延加工业', keywords: ['铝材加工', '铜材加工', '有色金属'] },
      { id: 'c33-metal-products', code: '33', name: '金属制品业', keywords: ['金属制品', '五金制品', '不锈钢制品', '模具', '紧固件', '金属加工'] },
      { id: 'c34-general-equipment', code: '34', name: '通用设备制造业', keywords: ['机械加工', '机电设备', '轴承', '泵阀', '压缩机', '传动设备'] },
      { id: 'c35-special-equipment', code: '35', name: '专用设备制造业', keywords: ['智能装备', '自动化设备', '数控设备', '工业设备', '机器人'] },
      { id: 'c36-auto', code: '36', name: '汽车制造业', keywords: ['汽车零部件', '汽车配件', '汽车空调', '汽车部件', '汽配公司', '新能源汽车零部件'] },
      { id: 'c37-transport-equipment', code: '37', name: '铁路、船舶、航空航天和其他运输设备制造业', keywords: ['轨道交通设备', '船舶配件', '航空零部件'] },
      { id: 'c38-electrical', code: '38', name: '电气机械和器材制造业', keywords: ['电机', '电气设备', '电线电缆', '电池', '新能源设备'] },
      { id: 'c39-electronics', code: '39', name: '计算机、通信和其他电子设备制造业', keywords: ['电子元器件', '电子装配', '半导体设备', '通信设备', '电子设备'] },
      { id: 'c40-instrument', code: '40', name: '仪器仪表制造业', keywords: ['仪器仪表', '检测设备', '传感器', '计量设备'] },
      { id: 'c42-recycle', code: '42', name: '废弃资源综合利用业', keywords: ['资源回收', '再生资源', '固废利用'] },
      { id: 'c43-repair', code: '43', name: '金属制品、机械和设备修理业', keywords: ['设备维修', '机械维修', '机电维修'] }
    ]
  },
  {
    id: 'd-utilities',
    code: 'D',
    name: '电力、热力、燃气及水生产和供应业',
    children: [
      { id: 'd44-power', code: '44', name: '电力、热力生产和供应业', keywords: ['电力工程', '光伏电站', '热力供应', '新能源电力'] },
      { id: 'd45-gas', code: '45', name: '燃气生产和供应业', keywords: ['燃气公司', '天然气供应', '燃气工程'] },
      { id: 'd46-water', code: '46', name: '水的生产和供应业', keywords: ['供水公司', '污水处理', '水务公司'] }
    ]
  },
  {
    id: 'e-construction',
    code: 'E',
    name: '建筑业',
    children: [
      { id: 'e47-house', code: '47', name: '房屋建筑业', keywords: ['建筑工程', '房建工程', '施工总承包'] },
      { id: 'e48-civil', code: '48', name: '土木工程建筑业', keywords: ['市政工程', '路桥工程', '基础设施工程'] },
      { id: 'e49-installation', code: '49', name: '建筑安装业', keywords: ['机电安装', '设备安装', '钢结构安装'] },
      { id: 'e50-decoration', code: '50', name: '建筑装饰、装修和其他建筑业', keywords: ['装饰工程', '装修材料', '门窗加工'] }
    ]
  },
  {
    id: 'f-wholesale-retail',
    code: 'F',
    name: '批发和零售业',
    children: [
      { id: 'f51-wholesale', code: '51', name: '批发业', keywords: ['工业品批发', '五金机电', '机械配件', '原材料贸易'] },
      { id: 'f52-retail', code: '52', name: '零售业', keywords: ['汽配批发', '建材市场', '家居卖场'] }
    ]
  },
  {
    id: 'g-transport-storage',
    code: 'G',
    name: '交通运输、仓储和邮政业',
    children: [
      { id: 'g54-road', code: '54', name: '道路运输业', keywords: ['货运', '运输公司', '物流运输', '专线物流'] },
      { id: 'g58-multimodal', code: '58', name: '多式联运和运输代理业', keywords: ['货运代理', '多式联运', '供应链管理'] },
      { id: 'g59-loading', code: '59', name: '装卸搬运和仓储业', keywords: ['仓储物流', '仓库', '冷链仓储', '电商仓储', '供应链仓储', '装卸搬运'] },
      { id: 'g60-post', code: '60', name: '邮政业', keywords: ['快递分拨', '邮政物流', '快递仓储'] }
    ]
  },
  {
    id: 'h-hotel-catering',
    code: 'H',
    name: '住宿和餐饮业',
    children: [
      { id: 'h61-hotel', code: '61', name: '住宿业', keywords: ['酒店用品', '民宿管理', '洗涤仓储'] },
      { id: 'h62-catering', code: '62', name: '餐饮业', keywords: ['中央厨房', '餐饮供应链', '食品配送', '预制菜'] }
    ]
  },
  {
    id: 'i-information',
    code: 'I',
    name: '信息传输、软件和信息技术服务业',
    children: [
      { id: 'i63-telecom', code: '63', name: '电信、广播电视和卫星传输服务', keywords: ['通信服务', '通信工程', '信息传输设备'] },
      { id: 'i64-internet', code: '64', name: '互联网和相关服务', keywords: ['互联网服务', '电商仓储', '工业互联网'] },
      { id: 'i65-software', code: '65', name: '软件和信息技术服务业', keywords: ['软件开发', '信息技术', '数字化工厂', '物联网系统'] }
    ]
  },
  {
    id: 'j-finance',
    code: 'J',
    name: '金融业',
    children: [
      { id: 'j66-money', code: '66', name: '货币金融服务', keywords: ['金融服务', '银行网点', '供应链金融'] },
      { id: 'j67-capital', code: '67', name: '资本市场服务', keywords: ['投资管理', '产业基金', '股权投资'] },
      { id: 'j68-insurance', code: '68', name: '保险业', keywords: ['保险服务', '财产保险', '企业保险'] }
    ]
  },
  { id: 'k-real-estate', code: 'K', name: '房地产业', children: [{ id: 'k70-real-estate', code: '70', name: '房地产业', keywords: ['产业园', '厂房租赁', '园区运营', '物业管理', '标准厂房'] }] },
  {
    id: 'l-lease-business',
    code: 'L',
    name: '租赁和商务服务业',
    children: [
      { id: 'l71-lease', code: '71', name: '租赁业', keywords: ['设备租赁', '机械租赁', '厂房租赁', '仓储租赁'] },
      { id: 'l72-business', code: '72', name: '商务服务业', keywords: ['供应链管理', '企业管理', '产业服务', '招商服务'] }
    ]
  },
  {
    id: 'm-research-tech',
    code: 'M',
    name: '科学研究和技术服务业',
    children: [
      { id: 'm73-research', code: '73', name: '研究和试验发展', keywords: ['研发中心', '工程技术中心', '实验室', '新材料研发'] },
      { id: 'm74-tech-service', code: '74', name: '专业技术服务业', keywords: ['检测认证', '工程设计', '技术服务', '工业设计'] },
      { id: 'm75-tech-promotion', code: '75', name: '科技推广和应用服务业', keywords: ['科技推广', '技术转化', '智能制造服务'] }
    ]
  },
  {
    id: 'n-environment',
    code: 'N',
    name: '水利、环境和公共设施管理业',
    children: [
      { id: 'n76-water', code: '76', name: '水利管理业', keywords: ['水利工程', '水资源管理', '水利设备'] },
      { id: 'n77-eco', code: '77', name: '生态保护和环境治理业', keywords: ['环保工程', '固废处理', '污水处理', '废气治理'] },
      { id: 'n78-public', code: '78', name: '公共设施管理业', keywords: ['公共设施', '园区服务', '市政维护'] }
    ]
  },
  {
    id: 'o-resident-service',
    code: 'O',
    name: '居民服务、修理和其他服务业',
    children: [
      { id: 'o80-resident', code: '80', name: '居民服务业', keywords: ['居民服务', '洗涤服务', '后勤服务'] },
      { id: 'o81-repair', code: '81', name: '机动车、电子产品和日用产品修理业', keywords: ['汽车维修', '设备维修', '电子产品维修'] },
      { id: 'o82-other-service', code: '82', name: '其他服务业', keywords: ['清洗服务', '后勤外包', '消杀服务'] }
    ]
  },
  { id: 'p-education', code: 'P', name: '教育', children: [{ id: 'p83-education', code: '83', name: '教育', keywords: ['职业培训', '技能培训', '产业学院', '实训基地'] }] },
  {
    id: 'q-health',
    code: 'Q',
    name: '卫生和社会工作',
    children: [
      { id: 'q84-health', code: '84', name: '卫生', keywords: ['医疗服务', '医疗器械', '医学检验'] },
      { id: 'q85-social', code: '85', name: '社会工作', keywords: ['康养产业', '养老服务', '护理服务'] }
    ]
  },
  {
    id: 'r-culture-sports',
    code: 'R',
    name: '文化、体育和娱乐业',
    children: [
      { id: 'r86-news', code: '86', name: '新闻和出版业', keywords: ['出版印刷', '文化传播', '数字出版'] },
      { id: 'r87-radio-film', code: '87', name: '广播、电视、电影和录音制作业', keywords: ['影视制作', '摄影基地', '传媒设备'] },
      { id: 'r88-culture-art', code: '88', name: '文化艺术业', keywords: ['文创产品', '艺术品加工', '展陈制作'] },
      { id: 'r89-sports', code: '89', name: '体育', keywords: ['体育用品', '运动装备', '健身器材'] }
    ]
  },
  {
    id: 's-public-admin',
    code: 'S',
    name: '公共管理、社会保障和社会组织',
    children: [
      { id: 's92-state', code: '92', name: '国家机构', keywords: ['政务服务', '公共设施'] },
      { id: 's95-mass', code: '95', name: '群众团体、社会团体和其他成员组织', keywords: ['协会', '商会', '行业组织'] }
    ]
  },
  { id: 't-international', code: 'T', name: '国际组织', children: [{ id: 't97-international', code: '97', name: '国际组织', keywords: ['国际组织', '外商机构', '国际服务'] }] }
]

export const defaultIndustryIds = ['c36-auto', 'c34-general-equipment', 'c33-metal-products', 'g59-loading']
