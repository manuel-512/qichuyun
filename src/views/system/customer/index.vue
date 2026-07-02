<template>
  <div class="app-container">
    <header class="customer-page-header">
      <div>
        <p class="customer-page-kicker">CUSTOMER WORKSPACE</p>
        <h1>客户管理</h1>
        <p>共 {{ statistics.totalCount || total || 0 }} 位客户，快速筛选、跟进并维护完整客情台账。</p>
      </div>
      <div class="customer-header-actions">
        <el-button plain @click="analyticsExpanded = !analyticsExpanded">
          {{ analyticsExpanded ? '收起数据洞察' : '查看数据洞察' }}
        </el-button>
        <el-button type="primary" icon="Plus" @click="handleAdd" v-hasPermi="['system:customer:add']">新增客户</el-button>
      </div>
    </header>

    <!-- 统计卡片 -->
    <el-row :gutter="14" class="mb20 customer-stats-row">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.totalCount || 0 }}</div>
            <div class="stat-label">客户总数</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.potentialCount || 0 }}</div>
            <div class="stat-label">潜在客户</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.intentionCount || 0 }}</div>
            <div class="stat-label">意向客户</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="stat-card">
            <div class="stat-value">{{ statistics.dealCount || 0 }}</div>
            <div class="stat-label">成交客户</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 可视化图表区域 -->
    <el-row v-show="analyticsExpanded" :gutter="14" class="mb20 customer-chart-row">
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">客户区域分布</span>
          </template>
          <div ref="regionChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">客户面积分布</span>
          </template>
          <div ref="areaChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row v-show="analyticsExpanded" :gutter="14" class="mb20 customer-chart-row">
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">行业类型分布</span>
          </template>
          <div ref="industryChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover" class="chart-card">
          <template #header>
            <span class="chart-title">主营产品分布</span>
          </template>
          <div ref="productChartRef" class="chart-container"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 搜索表单 -->
    <el-form
      :model="queryParams"
      ref="queryRef"
      :inline="true"
      class="customer-filter-card"
      :class="{ 'show-advanced': advancedFiltersExpanded }"
    >
      <el-form-item label="客户名称" prop="customerName">
        <el-input v-model="queryParams.customerName" placeholder="请输入客户名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="联系人" prop="contactPerson">
        <el-input v-model="queryParams.contactPerson" placeholder="请输入联系人" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="客户状态" prop="customerStatus">
        <el-select v-model="queryParams.customerStatus" placeholder="请选择客户状态" clearable>
          <el-option label="潜在客户" value="0" />
          <el-option label="意向客户" value="1" />
          <el-option label="成交客户" value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="visitStatus">
        <el-select v-model="queryParams.visitStatus" placeholder="请选择状态" clearable>
          <el-option label="到访" value="到访" />
          <el-option label="非到访" value="非到访" />
          <el-option label="交付" value="交付" />
          <el-option label="签约" value="签约" />
        </el-select>
      </el-form-item>
      <el-form-item label="意向" prop="intention">
        <el-select v-model="queryParams.intention" placeholder="请选择意向" clearable>
          <el-option label="高" value="高" />
          <el-option label="一般" value="一般" />
          <el-option label="无" value="无" />
          <el-option label="非本案客户" value="非本案客户" />
        </el-select>
      </el-form-item>
      <el-form-item label="客户分类" prop="customerCategory">
        <el-select v-model="queryParams.customerCategory" placeholder="请选择客户分类" clearable>
          <el-option label="A类客户" value="A" />
          <el-option label="B类客户" value="B" />
          <el-option label="C类客户" value="C" />
          <el-option label="D类客户" value="D" />
        </el-select>
      </el-form-item>
      <el-form-item label="区域" prop="region">
        <el-input v-model="queryParams.region" placeholder="请输入区域" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="主营产品" prop="mainProducts">
        <el-input v-model="queryParams.mainProducts" placeholder="请输入主营产品" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="行业类型" prop="industryType">
        <el-input v-model="queryParams.industryType" placeholder="请输入行业类型" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="面积" class="range-filter-item">
        <div class="range-filter">
          <el-input-number
            v-model="queryParams.areaMin"
            :min="0"
            :precision="0"
            :controls="false"
            placeholder="最小"
            @keyup.enter="handleQuery"
          />
          <span class="range-filter-separator">-</span>
          <el-input-number
            v-model="queryParams.areaMax"
            :min="0"
            :precision="0"
            :controls="false"
            placeholder="最大"
            @keyup.enter="handleQuery"
          />
        </div>
      </el-form-item>
      <el-form-item label="需求面积" class="range-filter-item">
        <div class="range-filter">
          <el-input-number
            v-model="queryParams.requiredAreaMin"
            :min="0"
            :precision="0"
            :controls="false"
            placeholder="最小"
            @keyup.enter="handleQuery"
          />
          <span class="range-filter-separator">-</span>
          <el-input-number
            v-model="queryParams.requiredAreaMax"
            :min="0"
            :precision="0"
            :controls="false"
            placeholder="最大"
            @keyup.enter="handleQuery"
          />
        </div>
      </el-form-item>
      <el-form-item label="渠道" prop="visitChannel">
        <el-input v-model="queryParams.visitChannel" placeholder="请输入渠道" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="招商专员" prop="createBy">
        <el-select v-model="queryParams.createBy" placeholder="请选择招商专员" clearable>
          <el-option v-for="item in createByList" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="跟进排序" prop="followTimeSort">
        <el-select v-model="queryParams.followTimeSort" placeholder="请选择跟进时间排序" clearable @change="handleQuery">
          <el-option label="最新跟进优先" value="desc" />
          <el-option label="最老跟进优先" value="asc" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        <el-button link type="primary" @click="advancedFiltersExpanded = !advancedFiltersExpanded">
          {{ advancedFiltersExpanded ? '收起筛选' : '更多筛选' }}
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 操作按钮 -->
    <el-row :gutter="10" class="mb8 customer-toolbar">
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" @click="handleExport" v-hasPermi="['system:customer:export']">导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="Upload" @click="handleLedgerImportOpen" v-hasPermi="['system:customer:import']">台账导入</el-button>
      </el-col>
      <el-col v-if="isSuperAdmin" :span="1.5">
        <el-dropdown trigger="click">
          <el-button plain>更多管理</el-button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item @click="handleChangeLogOpen">变更日志</el-dropdown-item>
              <el-dropdown-item divided class="customer-danger-menu-item" @click="handleClearAllCustomersForTest">测试清空客户</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-col>
    </el-row>

    <div class="customer-list-heading">
      <div class="customer-status-tabs" role="tablist" aria-label="客户状态筛选">
        <button
          v-for="tab in customerStatusTabs"
          :key="tab.value"
          type="button"
          :class="{ active: String(queryParams.customerStatus ?? '') === tab.value }"
          @click="applyCustomerStatusFilter(tab.value)"
        >
          {{ tab.label }} <span>{{ tab.count }}</span>
        </button>
      </div>
      <div class="customer-view-switch" aria-label="客户表格视图">
        <button type="button" :class="{ active: tableView === 'compact' }" @click="tableView = 'compact'">客户视图</button>
        <button type="button" :class="{ active: tableView === 'ledger' }" @click="tableView = 'ledger'">完整台账</button>
      </div>
    </div>

    <!-- 数据表格 -->
    <el-table v-if="tableView === 'compact'" v-loading="loading" :data="customerList" class="customer-table customer-compact-table" @sort-change="handleSortChange">
      <el-table-column label="客户名称" min-width="180" show-overflow-tooltip>
        <template #default="scope">
          <button type="button" class="customer-name-cell" @click="handleShowDetail(scope.row)">
            <span class="customer-name-icon"><el-icon><OfficeBuilding /></el-icon></span>
            <span>
              <strong>{{ scope.row.customerName || '-' }}</strong>
              <small>{{ scope.row.companyAddress || scope.row.region || '地址待完善' }}</small>
            </span>
          </button>
        </template>
      </el-table-column>
      <el-table-column label="联系人" min-width="130">
        <template #default="scope">
          <div class="customer-contact-cell">
            <strong>{{ scope.row.contactPerson || '-' }}</strong>
            <span>{{ scope.row.contactPhone || '电话待完善' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="行业 / 地区" min-width="130">
        <template #default="scope">
          <div class="customer-secondary-cell">
            <strong>{{ scope.row.industryType || '行业待完善' }}</strong>
            <span>{{ scope.row.region || '-' }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="意向等级" width="95" align="center">
        <template #default="scope">
          <el-tag :type="intentionTagType(scope.row.intention)" effect="light" round>{{ scope.row.intention || '未填写' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="最近跟进" prop="lastFollowTime" min-width="115" sortable="custom" :sort-orders="['descending', 'ascending']">
        <template #default="scope">
          <div class="customer-secondary-cell">
            <strong>{{ recentFollowDate(scope.row) || '暂无记录' }}</strong>
            <span>{{ recentFollowSummary(scope.row) }}</span>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="负责人" width="100">
        <template #default="scope">
          <span class="customer-owner-cell"><el-icon><User /></el-icon>{{ scope.row.ownerName || scope.row.createByRealName || scope.row.createBy || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="95" align="center">
        <template #default="scope">
          <el-tag :type="customerStatusTagType(scope.row.customerStatus)" effect="plain" round>{{ displayCustomerStatus(scope.row.customerStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right" align="center">
        <template #default="scope">
          <el-button type="primary" size="small" @click="handleShowDetail(scope.row)" v-hasPermi="['system:customer:list']">查看详情</el-button>
          <el-button link type="primary" @click="handleUpdate(scope.row)" v-hasPermi="['system:customer:edit']">修改</el-button>
          <el-button link type="danger" @click="handleDelete(scope.row)" v-hasPermi="['system:customer:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-table v-else v-loading="loading" :data="customerList" border class="customer-table customer-ledger-table">
      <el-table-column label="客情台账字段" align="center">
        <el-table-column label="状态" align="center" prop="visitStatus" width="90" />
        <el-table-column label="到访次数" align="center" prop="visitCount" width="90" />
        <el-table-column label="企业名称" align="center" width="180" show-overflow-tooltip>
          <template #default="scope">
            <el-link type="primary" @click="handleShowDetail(scope.row)">{{ scope.row.customerName }}</el-link>
          </template>
        </el-table-column>
        <el-table-column label="联系人" align="center" prop="contactPerson" width="100" />
        <el-table-column label="性别" align="center" prop="gender" width="70" />
        <el-table-column label="联系电话" align="center" prop="contactPhone" width="150" show-overflow-tooltip />
        <el-table-column label="意向" align="center" prop="intention" width="100" />
        <el-table-column label="区域" align="center" prop="region" width="100" />
        <el-table-column label="企业地址" align="center" prop="companyAddress" width="220" show-overflow-tooltip />
        <el-table-column label="行业代码/类别" align="center" prop="industryType" width="150" show-overflow-tooltip />
        <el-table-column label="主营产品" align="center" prop="mainProducts" width="180" show-overflow-tooltip />
        <el-table-column label="上年产值/万" align="center" prop="outputValue" width="120" />
        <el-table-column label="上年税收/万" align="center" prop="taxRevenue" width="120" />
        <el-table-column label="场地性质" align="center" prop="siteNature" width="100" />
        <el-table-column label="租金/元" align="center" prop="rent" width="110" />
        <el-table-column label="面积㎡" align="center" prop="area" width="100" />
        <el-table-column label="企业痛点" align="center" prop="painPoints" width="180" show-overflow-tooltip />
        <el-table-column label="成交抗性" align="center" prop="dealResistance" width="180" show-overflow-tooltip />
        <el-table-column label="需求面积/㎡" align="center" prop="requiredArea" width="120" />
        <el-table-column label="需求户型" align="center" prop="requiredLayout" width="120" show-overflow-tooltip />
        <el-table-column label="宿舍数量" align="center" prop="dormitoryCount" width="100" />
        <el-table-column label="车位" align="center" prop="parkingSpaces" width="80" />
        <el-table-column label="到访日期" align="center" prop="visitDate" width="120" />
        <el-table-column label="到访渠道" align="center" prop="visitChannel" width="120" show-overflow-tooltip />
        <el-table-column label="客情" align="center" prop="customerSituation" width="260" show-overflow-tooltip />
        <el-table-column label="客户分类" align="center" prop="customerCategory" width="100" />
        <el-table-column label="归属人员" align="center" width="110">
          <template #default="scope">
            {{ scope.row.ownerName || scope.row.createByRealName || scope.row.createBy || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="拜访时间" align="center" prop="visitDate" width="120" />
      </el-table-column>
      <el-table-column label="其他字段" align="center">
        <el-table-column label="客户状态" align="center" width="100">
          <template #default="scope">
            {{ displayCustomerStatus(scope.row.customerStatus) }}
          </template>
        </el-table-column>
        <el-table-column label="出生日期" align="center" prop="birthDate" width="120" />
        <el-table-column label="星座" align="center" prop="constellation" width="90" />
        <el-table-column label="土地类别" align="center" prop="landCategory" width="120" show-overflow-tooltip />
        <el-table-column label="供地/产业园" align="center" prop="landSupplyPark" width="130" show-overflow-tooltip />
        <el-table-column label="注册金/万" align="center" prop="registeredCapital" width="110" />
        <el-table-column label="需求楼层" align="center" prop="requiredFloor" width="110" show-overflow-tooltip />
        <el-table-column label="需求备注" align="center" prop="requiredSpaceNote" width="180" show-overflow-tooltip />
        <el-table-column label="跟单员" align="center" prop="follower" width="100" />
        <el-table-column label="备注" align="center" prop="remark" width="180" show-overflow-tooltip />
        <el-table-column label="厂房图片" align="center" width="120">
          <template #default="scope">
            <div v-if="scope.row.factoryImages" style="display: flex; gap: 4px; justify-content: center;">
              <el-image
                v-for="(img, idx) in scope.row.factoryImages.split(',').filter(p => p.trim()).slice(0, 3)"
                :key="idx"
                :src="baseUrl + img.trim()"
                style="width: 30px; height: 30px; border-radius: 4px; cursor: pointer;"
                fit="cover"
                @click="handlePreviewImages(scope.row.factoryImages, idx)"
              />
            </div>
            <span v-else style="color: #ccc;">-</span>
          </template>
        </el-table-column>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220" fixed="right">
        <template #default="scope">
          <el-button link type="primary" icon="View" @click="handleShowDetail(scope.row)" v-hasPermi="['system:customer:list']">详情</el-button>
          <el-button link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['system:customer:edit']">修改</el-button>
          <el-button link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['system:customer:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      class="customer-pagination"
      v-show="total > 0"
      :total="total"
      v-model:page="queryParams.pageNum"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改对话框 -->
    <el-dialog :title="title" v-model="open" width="1080px" append-to-body class="customer-form-dialog">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="112px" class="customer-form">
        <div class="customer-form-import">
          <el-form-item label="快速导入" class="customer-form-full">
            <el-upload
              ref="uploadRef"
              :limit="1"
              accept=".xlsx, .xls"
              :auto-upload="false"
              :on-change="handleExcelImport"
              :show-file-list="false"
              :before-upload="() => false"
            >
              <el-button type="success" plain icon="Upload">从Excel导入</el-button>
            </el-upload>
            <span class="customer-form-tip">上传 Excel 后自动填充本卡片，保存前请人工核对</span>
          </el-form-item>
        </div>

        <div class="customer-form-section">
          <div class="customer-form-section-title">客情台账字段</div>
          <div class="customer-form-grid">
            <el-form-item label="状态" prop="visitStatus">
              <el-select v-model="form.visitStatus" placeholder="请选择状态" clearable>
                <el-option label="到访" value="到访" />
                <el-option label="非到访" value="非到访" />
                <el-option label="交付" value="交付" />
                <el-option label="签约" value="签约" />
              </el-select>
            </el-form-item>
            <el-form-item label="到访次数" prop="visitCount">
              <el-input-number v-model="form.visitCount" :min="0" :precision="0" controls-position="right" placeholder="请输入到访次数" />
            </el-form-item>
            <el-form-item label="企业名称" prop="customerName">
              <el-input v-model="form.customerName" placeholder="请输入企业名称" />
            </el-form-item>
            <el-form-item label="联系人" prop="contactPerson">
              <el-input v-model="form.contactPerson" placeholder="请输入联系人" />
            </el-form-item>
            <el-form-item label="性别" prop="gender">
              <el-select v-model="form.gender" placeholder="请选择性别" clearable>
                <el-option label="男" value="男" />
                <el-option label="女" value="女" />
              </el-select>
            </el-form-item>
            <el-form-item label="联系电话" prop="contactPhone">
              <el-input v-model="form.contactPhone" placeholder="支持多个联系电话，可换行或用逗号分隔" />
            </el-form-item>
            <el-form-item label="意向" prop="intention">
              <el-select v-model="form.intention" placeholder="请选择意向" clearable>
                <el-option label="高" value="高" />
                <el-option label="一般" value="一般" />
                <el-option label="无" value="无" />
                <el-option label="非本案客户" value="非本案客户" />
              </el-select>
            </el-form-item>
            <el-form-item label="区域" prop="region">
              <el-input v-model="form.region" placeholder="请输入区域" />
            </el-form-item>
            <el-form-item label="企业地址" prop="companyAddress">
              <el-input v-model="form.companyAddress" placeholder="请输入企业地址" />
            </el-form-item>
            <el-form-item label="行业代码/类别" prop="industryType">
              <el-input v-model="form.industryType" placeholder="请输入行业代码或行业类别" />
            </el-form-item>
            <el-form-item label="主营产品" prop="mainProducts" class="customer-form-full">
              <el-input v-model="form.mainProducts" type="textarea" :autosize="{ minRows: 2, maxRows: 4 }" placeholder="请输入主营产品" />
            </el-form-item>
            <el-form-item label="上年产值/万" prop="outputValue">
              <el-input v-model="form.outputValueRaw" placeholder="支持 40万、20亿、500-600" @blur="syncRawNumbers" />
            </el-form-item>
            <el-form-item label="上年税收/万" prop="taxRevenue">
              <el-input v-model="form.taxRevenueRaw" placeholder="支持 40万、20亿、500-600" @blur="syncRawNumbers" />
            </el-form-item>
            <el-form-item label="场地性质" prop="siteNature">
              <el-input v-model="form.siteNature" placeholder="请输入场地性质" />
            </el-form-item>
            <el-form-item label="租金/元" prop="rent">
              <el-input v-model="form.rentRaw" placeholder="支持 30万/年、2000左右" @blur="syncRawNumbers" />
            </el-form-item>
            <el-form-item label="面积㎡" prop="area">
              <el-input v-model="form.areaRaw" placeholder="支持 500-600、20亩土地" @blur="syncRawNumbers" />
            </el-form-item>
            <el-form-item label="企业痛点" prop="painPoints" class="customer-form-full">
              <el-input v-model="form.painPoints" type="textarea" :autosize="{ minRows: 2, maxRows: 5 }" placeholder="请输入企业痛点" />
            </el-form-item>
            <el-form-item label="成交抗性" prop="dealResistance" class="customer-form-full">
              <el-input v-model="form.dealResistance" type="textarea" :autosize="{ minRows: 2, maxRows: 5 }" placeholder="请输入成交抗性" />
            </el-form-item>
            <el-form-item label="需求面积/㎡" prop="requiredArea">
              <el-input v-model="form.requiredAreaRaw" placeholder="支持 二楼700、2000左右、20亩土地" @blur="syncRawNumbers" />
            </el-form-item>
            <el-form-item label="需求户型" prop="requiredLayout">
              <el-input v-model="form.requiredLayout" placeholder="请输入需求户型" />
            </el-form-item>
            <el-form-item label="宿舍数量" prop="dormitoryCount">
              <el-input v-model="form.dormitoryCountRaw" placeholder="支持 44间" @blur="syncRawNumbers" />
            </el-form-item>
            <el-form-item label="车位" prop="parkingSpaces">
              <el-input-number v-model="form.parkingSpaces" :min="0" :precision="0" controls-position="right" placeholder="请输入车位数量" />
            </el-form-item>
            <el-form-item label="到访日期" prop="visitDate">
              <el-date-picker v-model="form.visitDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择到访日期" />
            </el-form-item>
            <el-form-item label="到访渠道" prop="visitChannel">
              <el-input v-model="form.visitChannel" placeholder="请输入到访渠道" />
            </el-form-item>
            <el-form-item label="客情" prop="customerSituation" class="customer-form-full">
              <el-input v-model="form.customerSituation" type="textarea" :autosize="{ minRows: 5, maxRows: 10 }" placeholder="请输入客情内容；保存后会同步生成跟进记录" />
            </el-form-item>
            <el-form-item label="客户分类" prop="customerCategory">
              <el-select v-model="form.customerCategory" placeholder="请选择客户分类" clearable>
                <el-option label="A类客户" value="A" />
                <el-option label="B类客户" value="B" />
                <el-option label="C类客户" value="C" />
                <el-option label="D类客户" value="D" />
              </el-select>
            </el-form-item>
            <el-form-item label="归属人员" prop="ownerName">
              <el-input :model-value="ownerDisplayName" disabled placeholder="新增时自动使用当前账号" />
            </el-form-item>
            <el-form-item label="拜访时间" prop="visitTimeRaw">
              <el-input v-model="form.visitTimeRaw" placeholder="例：25.08.18 26.1.30 26.3.13" @blur="syncVisitFieldsFromRaw()" />
            </el-form-item>
          </div>
        </div>

        <div class="customer-form-section">
          <div class="customer-form-section-title">其他字段</div>
          <div class="customer-form-grid">
            <el-form-item label="客户状态" prop="customerStatus">
              <el-select v-model="form.customerStatus" placeholder="请选择客户状态" clearable>
                <el-option label="潜在客户" :value="0" />
                <el-option label="意向客户" :value="1" />
                <el-option label="成交客户" :value="2" />
              </el-select>
            </el-form-item>
            <el-form-item label="出生日期" prop="birthDate">
              <el-date-picker v-model="form.birthDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择出生日期" />
            </el-form-item>
            <el-form-item label="星座" prop="constellation">
              <el-input v-model="form.constellation" placeholder="选择出生日期后自动生成" disabled />
            </el-form-item>
            <el-form-item label="土地类别" prop="landCategory">
              <el-input v-model="form.landCategory" placeholder="请输入土地类别" />
            </el-form-item>
            <el-form-item label="供地/产业园" prop="landSupplyPark">
              <el-input v-model="form.landSupplyPark" placeholder="请输入供地/产业园" />
            </el-form-item>
            <el-form-item label="注册金/万" prop="registeredCapital">
              <el-input-number v-model="form.registeredCapital" :precision="2" :min="0" controls-position="right" placeholder="请输入注册金" />
            </el-form-item>
            <el-form-item label="需求楼层" prop="requiredFloor">
              <el-input v-model="form.requiredFloor" placeholder="例：二楼、整栋" />
            </el-form-item>
            <el-form-item label="需求备注" prop="requiredSpaceNote">
              <el-input v-model="form.requiredSpaceNote" placeholder="请输入空间诉求或补充说明" />
            </el-form-item>
            <el-form-item label="跟单员" prop="follower">
              <el-input v-model="form.follower" placeholder="请输入跟单员" />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" placeholder="请输入备注" />
            </el-form-item>
            <el-form-item label="厂房图片" prop="factoryImages" class="customer-form-full">
              <el-upload
                :action="uploadUrl"
                :headers="uploadHeaders"
                list-type="picture-card"
                :file-list="fileList"
                :on-success="handleUploadSuccess"
                :on-remove="handleRemove"
                :before-upload="beforeUpload"
                multiple
              >
                <el-icon><Plus /></el-icon>
              </el-upload>
            </el-form-item>
          </div>
        </div>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button v-if="!form.id" type="primary" @click="submitForm" v-hasPermi="['system:customer:add']">确 定</el-button>
          <el-button v-if="form.id" type="primary" @click="submitForm" v-hasPermi="['system:customer:edit']">确 定</el-button>
          <el-button @click="cancel">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 客情台账批量导入 -->
    <el-dialog v-model="ledgerDialogVisible" title="客情台账批量导入" width="1120px" append-to-body destroy-on-close class="ledger-import-dialog">
      <el-steps :active="ledgerActiveStep" finish-status="success" simple class="ledger-steps">
        <el-step title="上传文件" />
        <el-step title="预览核对" />
        <el-step title="确认写入" />
        <el-step title="完成" />
      </el-steps>

      <el-tabs v-model="ledgerTab" class="ledger-tabs" @tab-change="handleLedgerTabChange">
        <el-tab-pane label="导入预览" name="import">
          <div class="ledger-upload-row">
            <el-upload
              ref="ledgerUploadRef"
              class="ledger-upload"
              drag
              accept=".xlsx,.xls"
              :limit="1"
              :auto-upload="false"
              :on-change="handleLedgerFileChange"
              :on-remove="handleLedgerFileRemove"
              :before-upload="() => false"
            >
              <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
              <div class="el-upload__text">将文件拖到此处，或 <em>选择 Excel</em></div>
              <template #tip>
                <div class="el-upload__tip">支持 .xlsx / .xls，预览不会写入数据库</div>
              </template>
            </el-upload>
            <div class="ledger-upload-side">
              <div class="ledger-file-name">{{ ledgerFile?.name || '尚未选择文件' }}</div>
              <div class="ledger-file-meta">
                <el-tag size="small" type="info">总表优先</el-tag>
                <el-tag size="small" type="info">人员表补齐</el-tag>
                <el-tag size="small" type="info">跟进记录拆分</el-tag>
                <el-tag size="small" type="info">来源追踪</el-tag>
              </div>
              <div class="ledger-actions">
                <el-button type="primary" icon="Search" :loading="ledgerPreviewLoading" :disabled="!ledgerFile" @click="handleLedgerPreview">开始预览</el-button>
                <el-button :disabled="ledgerPreviewLoading || ledgerCommitLoading" @click="resetLedgerImport">清空</el-button>
              </div>
            </div>
          </div>

          <template v-if="ledgerPreview">
            <div class="ledger-metric-grid">
              <div v-for="item in ledgerPreviewMetrics" :key="item.label" class="ledger-metric">
                <div class="ledger-metric-value">{{ item.value }}</div>
                <div class="ledger-metric-label">{{ item.label }}</div>
              </div>
            </div>

            <el-row :gutter="12" class="ledger-summary-row">
              <el-col :span="12">
                <div class="ledger-section">
                  <div class="ledger-section-title">字段融合</div>
                  <el-table :data="ledgerMergeRows" size="small" height="180" empty-text="暂无字段融合统计">
                    <el-table-column label="类型" prop="label" min-width="120" />
                    <el-table-column label="字段" prop="name" min-width="160" show-overflow-tooltip />
                    <el-table-column label="次数" prop="value" width="80" align="right" />
                  </el-table>
                </div>
              </el-col>
              <el-col :span="12">
                <div class="ledger-section">
                  <div class="ledger-section-title">匹配策略</div>
                  <el-table :data="mapEntries(ledgerPreview.matchStrategies, 8)" size="small" height="180" empty-text="暂无匹配策略统计">
                    <el-table-column label="策略" prop="name" min-width="180" show-overflow-tooltip />
                    <el-table-column label="行数" prop="value" width="90" align="right" />
                  </el-table>
                </div>
              </el-col>
            </el-row>

            <div v-if="ledgerHasConflicts" class="ledger-section ledger-conflict-section">
              <div class="ledger-section-title">
                冲突处理
                <el-tag type="warning" size="small">{{ num(ledgerPreview.conflictFieldCount) }} 个字段</el-tag>
              </div>
              <el-alert
                title="策略只处理总表与人员分表冲突；已有客户非空字段仍按后端安全规则保留。"
                type="warning"
                show-icon
                :closable="false"
                class="ledger-conflict-alert"
              />
              <el-radio-group v-model="ledgerMergeConflictStrategy" class="ledger-conflict-radio">
                <el-radio-button v-for="item in ledgerConflictStrategyOptions" :key="item.value" :label="item.value">
                  {{ item.label }}
                </el-radio-button>
              </el-radio-group>
              <el-table :data="ledgerConflictRows" size="small" max-height="220" empty-text="暂无冲突字段">
                <el-table-column label="字段" prop="name" min-width="160" show-overflow-tooltip />
                <el-table-column label="冲突次数" prop="value" width="100" align="right" />
                <el-table-column label="字段策略" width="190">
                  <template #default="scope">
                    <el-select v-model="ledgerFieldConflictStrategies[scope.row.name]" placeholder="跟随全局" clearable>
                      <el-option label="跟随全局" value="" />
                      <el-option v-for="item in ledgerConflictStrategyOptions" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </template>
                </el-table-column>
              </el-table>
            </div>

            <div class="ledger-section">
              <div class="ledger-section-title">Sheet 概览</div>
              <el-table :data="ledgerPreview.sheets || []" size="small" max-height="220" empty-text="暂无Sheet数据">
                <el-table-column label="Sheet" prop="sheetName" min-width="130" show-overflow-tooltip />
                <el-table-column label="导入源" width="90" align="center">
                  <template #default="scope">
                    <el-tag :type="scope.row.sourceSheet ? 'success' : 'info'" size="small">{{ scope.row.sourceSheet ? '是' : '否' }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="总表" width="80" align="center">
                  <template #default="scope">
                    <el-tag :type="scope.row.masterSheet ? 'warning' : 'info'" size="small">{{ scope.row.masterSheet ? '是' : '否' }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="表头行" prop="headerRow" width="80" align="right" />
                <el-table-column label="数据行" prop="dataRows" width="90" align="right" />
                <el-table-column label="有效行" prop="validRows" width="90" align="right" />
                <el-table-column label="说明行" prop="skippedInstructionRows" width="90" align="right" />
                <el-table-column label="空关键行" prop="blankKeyRows" width="100" align="right" />
              </el-table>
            </div>

            <div class="ledger-section">
              <div class="ledger-section-title">
                预览问题
                <el-tag v-if="ledgerPreview.issuesTruncated" type="warning" size="small">仅显示前部分</el-tag>
              </div>
              <el-table :data="ledgerPreview.issues || []" size="small" max-height="260" empty-text="暂无预览问题">
                <el-table-column label="级别" prop="level" width="90">
                  <template #default="scope">
                    <el-tag :type="issueLevelType(scope.row.level)" size="small">{{ scope.row.level || '-' }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="Sheet" prop="sheetName" width="120" show-overflow-tooltip />
                <el-table-column label="行号" prop="rowNumber" width="76" align="right" />
                <el-table-column label="字段" prop="fieldName" width="120" show-overflow-tooltip />
                <el-table-column label="类型" prop="issueType" width="170" show-overflow-tooltip />
                <el-table-column label="说明" prop="message" min-width="240" show-overflow-tooltip />
                <el-table-column label="脱敏摘要" prop="valueSummary" min-width="180" show-overflow-tooltip />
              </el-table>
            </div>

            <div v-if="ledgerCommitResult" class="ledger-section">
              <div class="ledger-section-title">提交结果</div>
              <div class="ledger-metric-grid ledger-result-grid">
                <div v-for="item in ledgerCommitMetrics" :key="item.label" class="ledger-metric">
                  <div class="ledger-metric-value">{{ item.value }}</div>
                  <div class="ledger-metric-label">{{ item.label }}</div>
                </div>
              </div>
            </div>
          </template>
        </el-tab-pane>

        <el-tab-pane label="批次历史" name="history">
          <el-table v-loading="ledgerHistoryLoading" :data="ledgerHistoryList" size="small" max-height="420" empty-text="暂无导入批次">
            <el-table-column label="批次" prop="batchId" width="80" align="right" />
            <el-table-column label="文件名" prop="fileName" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="scope">
                <el-tag :type="batchStatusType(scope.row.status)" size="small">{{ batchStatusText(scope.row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="有效客户" prop="validRows" width="90" align="right" />
            <el-table-column label="成功" prop="successCount" width="80" align="right" />
            <el-table-column label="新增" prop="insertCount" width="80" align="right" />
            <el-table-column label="更新" prop="updateCount" width="80" align="right" />
            <el-table-column label="阻断" prop="failureCount" width="80" align="right" />
            <el-table-column label="跟进" prop="followRecordCount" width="80" align="right" />
            <el-table-column label="拜访" prop="visitRecordCount" width="80" align="right" />
            <el-table-column label="操作人" prop="operatorName" width="100" show-overflow-tooltip />
            <el-table-column label="时间" prop="createTime" width="160" />
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="scope">
                <el-button link type="primary" @click="handleViewLedgerIssues(scope.row)">问题</el-button>
              </template>
            </el-table-column>
          </el-table>
          <pagination
            v-show="ledgerHistoryTotal > 0"
            :total="ledgerHistoryTotal"
            v-model:page="ledgerHistoryQuery.pageNum"
            v-model:limit="ledgerHistoryQuery.pageSize"
            @pagination="loadLedgerHistory"
          />
        </el-tab-pane>

        <el-tab-pane label="问题记录" name="issues">
          <div class="ledger-issue-filter">
            <el-input v-model="ledgerIssuesQuery.batchId" placeholder="批次ID" clearable style="width: 180px" @keyup.enter="handleLedgerIssueQuery" />
            <el-button type="primary" icon="Search" @click="handleLedgerIssueQuery">查询</el-button>
            <el-button icon="Refresh" @click="resetLedgerIssueQuery">重置</el-button>
          </div>
          <el-table v-loading="ledgerIssuesLoading" :data="ledgerIssueList" size="small" max-height="420" empty-text="暂无问题记录">
            <el-table-column label="级别" prop="severity" width="90">
              <template #default="scope">
                <el-tag :type="issueLevelType(scope.row.severity)" size="small">{{ scope.row.severity || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="批次" prop="batchId" width="80" align="right" />
            <el-table-column label="Sheet" prop="sourceSheet" width="120" show-overflow-tooltip />
            <el-table-column label="行号" prop="sourceRow" width="76" align="right" />
            <el-table-column label="字段" prop="fieldName" width="120" show-overflow-tooltip />
            <el-table-column label="类型" prop="issueType" width="170" show-overflow-tooltip />
            <el-table-column label="说明" prop="message" min-width="220" show-overflow-tooltip />
            <el-table-column label="建议" prop="handlingSuggestion" min-width="180" show-overflow-tooltip />
          </el-table>
          <pagination
            v-show="ledgerIssuesTotal > 0"
            :total="ledgerIssuesTotal"
            v-model:page="ledgerIssuesQuery.pageNum"
            v-model:limit="ledgerIssuesQuery.pageSize"
            @pagination="loadLedgerIssues"
          />
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <div class="dialog-footer ledger-footer">
          <div v-if="ledgerCommitResult" class="ledger-result">
            批次 {{ ledgerCommitResult.batchId || '-' }}：{{ ledgerCommitResult.message || batchStatusText(ledgerCommitResult.status) }}
          </div>
          <div class="ledger-footer-actions">
            <el-button @click="ledgerDialogVisible = false">关 闭</el-button>
            <el-button :disabled="!ledgerPreview?.token || ledgerCommitLoading" @click="handleLedgerCommit(true)">仅审计</el-button>
            <el-button type="success" :loading="ledgerCommitLoading" :disabled="!ledgerPreview?.token" @click="handleLedgerCommit(false)">正式写入</el-button>
          </div>
        </div>
      </template>
    </el-dialog>

    <!-- 客户变更日志 -->
    <el-dialog v-model="changeLogVisible" title="客户变更日志" width="1180px" append-to-body class="change-log-dialog">
      <el-form :model="changeLogQuery" :inline="true" class="change-log-filter">
        <el-form-item label="客户">
          <el-input v-model="changeLogQuery.customerName" placeholder="客户名称" clearable style="width: 160px" @keyup.enter="handleChangeLogQuery" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="changeLogQuery.operatorName" placeholder="账号/姓名" clearable style="width: 140px" @keyup.enter="handleChangeLogQuery" />
        </el-form-item>
        <el-form-item label="来源">
          <el-select v-model="changeLogQuery.changeSource" placeholder="全部来源" clearable style="width: 140px">
            <el-option v-for="item in changeSourceOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="changeLogQuery.changeType" placeholder="全部类型" clearable style="width: 110px">
            <el-option v-for="item in changeTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="字段">
          <el-input v-model="changeLogQuery.fieldLabel" placeholder="如客情/归属" clearable style="width: 140px" @keyup.enter="handleChangeLogQuery" />
        </el-form-item>
        <el-form-item label="批次">
          <el-input v-model="changeLogQuery.batchId" placeholder="批次ID" clearable style="width: 120px" @keyup.enter="handleChangeLogQuery" />
        </el-form-item>
        <el-form-item label="时间">
          <el-date-picker
            v-model="changeLogDateRange"
            type="daterange"
            range-separator="-"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 230px"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleChangeLogQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetChangeLogQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="changeLogLoading" :data="changeLogList" size="small" height="520" empty-text="暂无变更日志">
        <el-table-column label="时间" prop="operateTime" width="160" />
        <el-table-column label="客户" prop="customerName" min-width="170" show-overflow-tooltip />
        <el-table-column label="操作人" prop="operatorName" width="120" show-overflow-tooltip />
        <el-table-column label="来源" width="110">
          <template #default="scope">
            <el-tag :type="changeSourceTagType(scope.row.changeSource)" size="small">{{ changeSourceText(scope.row.changeSource) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="80">
          <template #default="scope">
            <el-tag :type="changeTypeTagType(scope.row.changeType)" size="small">{{ changeTypeText(scope.row.changeType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="字段" prop="fieldLabel" width="120" show-overflow-tooltip />
        <el-table-column label="旧值" prop="oldValue" min-width="190" show-overflow-tooltip>
          <template #default="scope">
            <span class="change-log-value">{{ displayChangeValue(scope.row.oldValue) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="新值" prop="newValue" min-width="190" show-overflow-tooltip>
          <template #default="scope">
            <span class="change-log-value">{{ displayChangeValue(scope.row.newValue) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="来源行" width="160" show-overflow-tooltip>
          <template #default="scope">
            {{ changeLogSourceLocation(scope.row) }}
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="changeLogTotal > 0"
        :total="changeLogTotal"
        v-model:page="changeLogQuery.pageNum"
        v-model:limit="changeLogQuery.pageSize"
        @pagination="loadChangeLogs"
      />
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="changeLogVisible = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 图片预览对话框 -->
    <el-dialog v-model="previewVisible" title="图片预览" width="900px" append-to-body>
      <div style="position: relative; height: 600px; display: flex; align-items: center; justify-content: center;">
        <el-image
          :src="previewImages[previewIndex]"
          :preview-src-list="previewImages"
          :initial-index="previewIndex"
          fit="contain"
          style="max-width: 100%; max-height: 100%;"
          hide-on-click-modal
        />
        <el-button
          v-if="previewIndex > 0"
          @click="previewIndex--"
          circle
          style="position: absolute; left: 20px; top: 50%; transform: translateY(-50%);"
        >
          <el-icon><ArrowLeft /></el-icon>
        </el-button>
        <el-button
          v-if="previewIndex < previewImages.length - 1"
          @click="previewIndex++"
          circle
          style="position: absolute; right: 20px; top: 50%; transform: translateY(-50%);"
        >
          <el-icon><ArrowRight /></el-icon>
        </el-button>
      </div>
      <div style="text-align: center; margin-top: 10px; color: #909399;">
        {{ previewIndex + 1 }} / {{ previewImages.length }}
      </div>
    </el-dialog>

    <!-- 客户详情对话框 -->
    <el-dialog v-model="detailVisible" title="客户详情" width="980px" append-to-body class="customer-detail-dialog">
      <div class="customer-form-section">
        <div class="customer-form-section-title">客情台账字段</div>
        <el-descriptions :column="2" border class="customer-detail-descriptions">
          <el-descriptions-item label="状态">{{ detailData.visitStatus || '-' }}</el-descriptions-item>
          <el-descriptions-item label="到访次数">{{ displayField(detailData.visitCount) }}</el-descriptions-item>
          <el-descriptions-item label="企业名称">{{ detailData.customerName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ detailData.contactPerson || '-' }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ detailData.gender || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">
            <div class="customer-detail-text">{{ detailData.contactPhone || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="意向">{{ detailData.intention || '-' }}</el-descriptions-item>
          <el-descriptions-item label="区域">{{ detailData.region || '-' }}</el-descriptions-item>
          <el-descriptions-item label="企业地址" :span="2">
            <div class="customer-detail-text">{{ detailData.companyAddress || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="行业代码/类别">{{ detailData.industryType || '-' }}</el-descriptions-item>
          <el-descriptions-item label="主营产品">
            <div class="customer-detail-text">{{ detailData.mainProducts || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="上年产值/万">{{ displayField(detailData.outputValue) }}</el-descriptions-item>
          <el-descriptions-item label="上年税收/万">{{ displayField(detailData.taxRevenue) }}</el-descriptions-item>
          <el-descriptions-item label="场地性质">{{ detailData.siteNature || '-' }}</el-descriptions-item>
          <el-descriptions-item label="租金/元">{{ displayField(detailData.rent) }}</el-descriptions-item>
          <el-descriptions-item label="面积㎡">{{ displayField(detailData.area) }}</el-descriptions-item>
          <el-descriptions-item label="企业痛点" :span="2">
            <div class="customer-detail-text">{{ detailData.painPoints || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="成交抗性" :span="2">
            <div class="customer-detail-text">{{ detailData.dealResistance || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="需求面积/㎡">{{ displayField(detailData.requiredArea) }}</el-descriptions-item>
          <el-descriptions-item label="需求户型">{{ detailData.requiredLayout || '-' }}</el-descriptions-item>
          <el-descriptions-item label="宿舍数量">{{ displayField(detailData.dormitoryCount) }}</el-descriptions-item>
          <el-descriptions-item label="车位">{{ displayField(detailData.parkingSpaces) }}</el-descriptions-item>
          <el-descriptions-item label="到访日期">{{ detailData.visitDate || '-' }}</el-descriptions-item>
          <el-descriptions-item label="到访渠道">{{ detailData.visitChannel || '-' }}</el-descriptions-item>
          <el-descriptions-item label="客情" :span="2">
            <div class="customer-detail-text customer-detail-long-text">{{ detailData.customerSituation || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="客户分类">{{ detailData.customerCategory || '-' }}</el-descriptions-item>
          <el-descriptions-item label="归属人员">{{ detailData.ownerName || detailData.createByRealName || detailData.createBy || '-' }}</el-descriptions-item>
          <el-descriptions-item label="拜访时间">{{ detailData.visitDate || '-' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <div class="customer-form-section">
        <div class="customer-form-section-title">其他字段</div>
        <el-descriptions :column="2" border class="customer-detail-descriptions">
          <el-descriptions-item label="客户状态">{{ displayCustomerStatus(detailData.customerStatus) }}</el-descriptions-item>
          <el-descriptions-item label="出生日期">{{ detailData.birthDate || '-' }}</el-descriptions-item>
          <el-descriptions-item label="星座">{{ detailData.constellation || '-' }}</el-descriptions-item>
          <el-descriptions-item label="土地类别">{{ detailData.landCategory || '-' }}</el-descriptions-item>
          <el-descriptions-item label="供地/产业园">{{ detailData.landSupplyPark || '-' }}</el-descriptions-item>
          <el-descriptions-item label="注册金/万">{{ displayField(detailData.registeredCapital) }}</el-descriptions-item>
          <el-descriptions-item label="需求楼层">{{ detailData.requiredFloor || '-' }}</el-descriptions-item>
          <el-descriptions-item label="需求备注">
            <div class="customer-detail-text">{{ detailData.requiredSpaceNote || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="跟单员">{{ detailData.follower || '-' }}</el-descriptions-item>
          <el-descriptions-item label="备注">
            <div class="customer-detail-text">{{ detailData.remark || '-' }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="厂房图片" :span="2">
            <div v-if="detailData.factoryImages" class="customer-detail-images">
              <el-image
                v-for="(img, idx) in detailData.factoryImages.split(',').filter(p => p.trim()).slice(0, 6)"
                :key="idx"
                :src="baseUrl + img.trim()"
                fit="cover"
                class="customer-detail-image"
                @click="handlePreviewImages(detailData.factoryImages, idx)"
              />
            </div>
            <span v-else>-</span>
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </el-dialog>

  </div>
</template>

<script setup name="Customer">
import {
  listCustomer,
  getCustomer,
  addCustomer,
  updateCustomer,
  delCustomer,
  clearAllCustomersForTest,
  getCustomerStatistics,
  previewCustomerLedgerImport,
  commitCustomerLedgerImport,
  listCustomerLedgerImportHistory,
  listCustomerLedgerImportIssues,
  listCustomerChangeLogs
} from '@/api/system/customer'
import { ref, reactive, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, ArrowLeft, ArrowRight, OfficeBuilding, UploadFilled, User } from '@element-plus/icons-vue'
import { getToken } from '@/utils/auth'
import useUserStore from '@/store/modules/user'
import { getXlsx, getEcharts } from '@/utils/lazy-loaders'
import { getConstellation } from '@/utils/constellation'
import { download } from '@/utils/request'

const userStore = useUserStore()
const isSuperAdmin = computed(() => Number(userStore.id) === 1)

// 统计数据
const statistics = ref({})
const analyticsExpanded = ref(false)
const advancedFiltersExpanded = ref(false)
const tableView = ref('compact')
// 遮罩层
const loading = ref(true)
// 总条数
const total = ref(0)
// 客户列表数据
const customerList = ref([])
// 弹出层标题
const title = ref('')
// 是否显示弹出层
const open = ref(false)
// 上传组件引用
const uploadRef = ref(null)
// 图表引用
const regionChartRef = ref(null)
const areaChartRef = ref(null)
const industryChartRef = ref(null)
const productChartRef = ref(null)
let regionChart = null
let areaChart = null
let industryChart = null
let productChart = null
let echarts = null

async function ensureEcharts() {
  if (!echarts) {
    echarts = await getEcharts()
  }
}

// 图片上传相关
const uploadUrl = ref(import.meta.env.VITE_APP_BASE_API + '/common/upload')
const uploadHeaders = ref({ Authorization: 'Bearer ' + getToken() })
const baseUrl = import.meta.env.VITE_APP_BASE_API
const fileList = ref([])
const previewVisible = ref(false)
const previewImages = ref([])
const previewIndex = ref(0)

// 客户详情相关
const detailVisible = ref(false)
const detailData = ref({})

// 招商专员列表
const createByList = ref([])

// 客情台账批量导入
const ledgerDialogVisible = ref(false)
const ledgerUploadRef = ref(null)
const ledgerTab = ref('import')
const ledgerActiveStep = ref(0)
const ledgerFile = ref(null)
const ledgerPreview = ref(null)
const ledgerCommitResult = ref(null)
const ledgerPreviewLoading = ref(false)
const ledgerCommitLoading = ref(false)
const ledgerHistoryLoading = ref(false)
const ledgerIssuesLoading = ref(false)
const ledgerHistoryList = ref([])
const ledgerHistoryTotal = ref(0)
const ledgerIssueList = ref([])
const ledgerIssuesTotal = ref(0)
const ledgerMergeConflictStrategy = ref('KEEP_MASTER')
const ledgerFieldConflictStrategies = reactive({})
const ledgerConflictStrategyOptions = [
  { label: '保留总表', value: 'KEEP_MASTER' },
  { label: '使用人员表', value: 'USE_PERSON' },
  { label: '跳过字段', value: 'SKIP_FIELD' },
  { label: '跳过客户', value: 'SKIP_ROW' }
]
const ledgerHistoryQuery = reactive({
  pageNum: 1,
  pageSize: 5
})
const ledgerIssuesQuery = reactive({
  pageNum: 1,
  pageSize: 8,
  batchId: undefined
})

// 客户变更日志
const changeLogVisible = ref(false)
const changeLogLoading = ref(false)
const changeLogList = ref([])
const changeLogTotal = ref(0)
const changeLogDateRange = ref([])
const changeLogQuery = reactive({
  pageNum: 1,
  pageSize: 20,
  customerName: undefined,
  operatorName: undefined,
  changeSource: undefined,
  changeType: undefined,
  fieldLabel: undefined,
  batchId: undefined
})
const changeSourceOptions = [
  { label: '手工维护', value: 'manual' },
  { label: '普通导入', value: 'normal_import' },
  { label: '台账导入', value: 'ledger_import' },
  { label: '认领', value: 'claim' },
  { label: '释放公海', value: 'release_pool' },
  { label: '转移', value: 'transfer' },
  { label: '管理员分配', value: 'admin_assign' }
]
const changeTypeOptions = [
  { label: '新增', value: 'create' },
  { label: '修改', value: 'update' },
  { label: '删除', value: 'delete' }
]

const ledgerPreviewMetrics = computed(() => {
  const p = ledgerPreview.value || {}
  return [
    { label: '来源Sheet', value: `${num(p.sourceSheetCount)}/${num(p.sheetCount)}` },
    { label: '总表客户行', value: num(p.masterRows) },
    { label: '人员表行', value: num(p.personRows) },
    { label: '有效客户行', value: num(p.validCustomerRows) },
    { label: '可补齐字段', value: num(p.fillableFieldCount) },
    { label: '冲突字段', value: num(p.conflictFieldCount) },
    { label: '预计跟进', value: num(p.estimatedFollowRecords) },
    { label: '预计拜访', value: num(p.estimatedVisitRecords) },
    { label: '警告', value: num(p.warningCount) },
    { label: '错误', value: num(p.errorCount) }
  ]
})

const ledgerMergeRows = computed(() => {
  return [
    ...mapEntries(ledgerPreview.value?.fillableFields, 6).map(item => ({ ...item, label: '可补齐' })),
    ...mapEntries(ledgerPreview.value?.conflictFields, 6).map(item => ({ ...item, label: '冲突' }))
  ]
})
const ledgerConflictRows = computed(() => mapEntries(ledgerPreview.value?.conflictFields, 50))
const ledgerHasConflicts = computed(() => num(ledgerPreview.value?.conflictFieldCount) > 0)

const ledgerCommitMetrics = computed(() => {
  const r = ledgerCommitResult.value || {}
  return [
    { label: '批次ID', value: r.batchId || '-' },
    { label: '状态', value: batchStatusText(r.status) },
    { label: '成功客户', value: num(r.successCount) },
    { label: '新增客户', value: num(r.insertCount) },
    { label: '更新客户', value: num(r.updateCount) },
    { label: '阻断客户', value: num(r.failureCount) },
    { label: '预计跟进', value: num(r.estimatedFollowRecords) },
    { label: '预计拜访', value: num(r.estimatedVisitRecords) },
    { label: '警告', value: num(r.warningCount) },
    { label: '错误', value: num(r.errorCount) }
  ]
})

// 查询参数
const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  customerName: undefined,
  contactPerson: undefined,
  customerStatus: undefined,
  visitStatus: undefined,
  intention: undefined,
  customerCategory: undefined,
  region: undefined,
  mainProducts: undefined,
  industryType: undefined,
  areaMin: undefined,
  areaMax: undefined,
  requiredAreaMin: undefined,
  requiredAreaMax: undefined,
  visitChannel: undefined,
  createBy: undefined,
  followTimeSort: undefined
})

const customerStatusTabs = computed(() => [
  { label: '全部客户', value: '', count: statistics.value.totalCount || total.value || 0 },
  { label: '潜在客户', value: '0', count: statistics.value.potentialCount || 0 },
  { label: '意向客户', value: '1', count: statistics.value.intentionCount || 0 },
  { label: '成交客户', value: '2', count: statistics.value.dealCount || 0 }
])

// 表单参数
const form = ref({})
const ownerDisplayName = computed(() => {
  return form.value.ownerName || userStore.nickName || userStore.name || userStore.userName || '当前账号'
})
// 表单校验
const rules = {
  customerName: [{ required: true, message: '客户名称不能为空', trigger: 'blur' }],
  contactPerson: [{ required: true, message: '联系人不能为空', trigger: 'blur' }],
  contactPhone: [{ required: true, message: '联系电话不能为空', trigger: 'blur' }]
}

const FULL_DATE_TOKEN_PATTERN = /((?:20)?\d{2})[./\-年]+\s*(\d{1,2})[./\-月]+\s*(\d{1,2})(?:日)?/g
const NUMBER_PATTERN = /\d+(?:\.\d+)?/g
const RANGE_SEPARATOR_PATTERN = /[-~～至到—]+/

function displayField(value) {
  return value === 0 || value ? value : '-'
}

function displayCustomerStatus(status) {
  const statusMap = {
    0: '潜在客户',
    1: '意向客户',
    2: '成交客户'
  }
  return statusMap[Number(status)] || '-'
}

function customerStatusTagType(status) {
  const typeMap = { 0: 'info', 1: 'warning', 2: 'success' }
  return typeMap[Number(status)] || 'info'
}

function intentionTagType(intention) {
  const typeMap = { 高: 'warning', 一般: 'primary', 无: 'info', 非本案客户: 'danger' }
  return typeMap[intention] || 'info'
}

function applyCustomerStatusFilter(value) {
  queryParams.customerStatus = value === '' ? undefined : value
  handleQuery()
}

function defaultCustomerForm() {
  return {
    id: undefined,
    customerName: undefined,
    contactPerson: undefined,
    contactPhone: undefined,
    gender: undefined,
    birthDate: undefined,
    constellation: undefined,
    customerStatus: 0,
    visitStatus: undefined,
    visitCount: undefined,
    intention: undefined,
    customerCategory: undefined,
    region: undefined,
    landCategory: undefined,
    landSupplyPark: undefined,
    companyAddress: undefined,
    factoryImages: undefined,
    industryType: undefined,
    mainProducts: undefined,
    outputValueRaw: undefined,
    outputValue: undefined,
    outputValueMin: undefined,
    outputValueMax: undefined,
    taxRevenueRaw: undefined,
    taxRevenue: undefined,
    taxRevenueMin: undefined,
    taxRevenueMax: undefined,
    registeredCapital: undefined,
    siteNature: undefined,
    rentRaw: undefined,
    rent: undefined,
    rentMin: undefined,
    rentMax: undefined,
    areaRaw: undefined,
    area: undefined,
    areaMin: undefined,
    areaMax: undefined,
    painPoints: undefined,
    dealResistance: undefined,
    customerSituation: undefined,
    requiredAreaRaw: undefined,
    requiredArea: undefined,
    requiredAreaMin: undefined,
    requiredAreaMax: undefined,
    requiredFloor: undefined,
    requiredSpaceNote: undefined,
    requiredLayout: undefined,
    dormitoryCountRaw: undefined,
    dormitoryCount: undefined,
    parkingSpaces: undefined,
    visitDate: undefined,
    visitTimeRaw: undefined,
    visitChannel: undefined,
    ownerId: undefined,
    ownerName: undefined,
    follower: undefined,
    remark: undefined
  }
}

function textValue(value) {
  if (value === undefined || value === null) return undefined
  const text = String(value).trim()
  return text === '' ? undefined : text
}

function normalizeExcelHeader(header) {
  return String(header ?? '')
    .replace(/（/g, '(')
    .replace(/）/g, ')')
    .replace(/㎡|m²|m2|M²|M2/g, '平米')
    .replace(/[ \u00A0　]/g, '')
    .trim()
}

function excelValue(dataMap, ...names) {
  for (const name of names) {
    const value = dataMap[normalizeExcelHeader(name)]
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      return value
    }
  }
  return undefined
}

function excelText(dataMap, ...names) {
  return textValue(excelValue(dataMap, ...names))
}

function findExcelHeaderIndex(rows) {
  const known = ['企业名称', '联系人', '联系电话', '状态', '到访次数', '意向', '客户分类', '归属人员', '拜访时间', '客情']
    .map(normalizeExcelHeader)
  const max = Math.min(rows.length, 8)
  for (let i = 0; i < max; i++) {
    const matched = (rows[i] || []).filter(cell => known.includes(normalizeExcelHeader(cell))).length
    if (matched >= 2) return i
  }
  return 0
}

function amountWanMultiplier(raw) {
  if (!raw) return 1
  if (raw.includes('亿')) return 10000
  if (raw.includes('千万')) return 1000
  return 1
}

function yuanMultiplier(raw) {
  if (!raw) return 1
  if (raw.includes('亿')) return 100000000
  if (raw.includes('万')) return 10000
  return 1
}

function areaMultiplier(raw) {
  return raw?.includes('亩') ? 666.67 : 1
}

function parseNumericRange(raw, multiplier = 1) {
  const text = textValue(raw)
  if (!text) return null
  const numbers = [...text.replace(/,/g, '').matchAll(NUMBER_PATTERN)].map(item => Number(item[0]) * multiplier)
  if (!numbers.length || numbers.some(Number.isNaN)) return null
  const hasRange = numbers.length > 1 && RANGE_SEPARATOR_PATTERN.test(text)
  const min = hasRange ? Math.min(numbers[0], numbers[1]) : numbers[0]
  const max = hasRange ? Math.max(numbers[0], numbers[1]) : numbers[0]
  return {
    value: Number(((min + max) / 2).toFixed(2)),
    min: Number(min.toFixed(2)),
    max: Number(max.toFixed(2))
  }
}

function formatNumber(value) {
  if (value === undefined || value === null || value === '') return undefined
  const number = Number(value)
  if (!Number.isFinite(number)) return String(value)
  return Number.isInteger(number) ? String(number) : String(Number(number.toFixed(2)))
}

function parseIntegerValue(raw) {
  const range = parseNumericRange(raw)
  return range ? Math.trunc(range.value) : undefined
}

function applyRawNumber(rawKey, valueKey, minKey, maxKey, multiplier) {
  const raw = form.value[rawKey]
  const range = parseNumericRange(raw, typeof multiplier === 'function' ? multiplier(raw) : multiplier)
  if (!range) return
  form.value[valueKey] = range.value
  if (minKey) form.value[minKey] = range.min
  if (maxKey) form.value[maxKey] = range.max
  form.value[rawKey] = formatNumber(range.value)
}

function extractFloor(raw) {
  const text = textValue(raw)
  if (!text) return undefined
  const match = text.match(/([一二三四五六七八九十\d]+)\s*[楼层]/)
  return match ? match[0].replace(/\s+/g, '') : undefined
}

function looksLikeSpaceNeed(raw) {
  const text = textValue(raw)
  return !!text && /整栋|幢|楼|层/.test(text)
}

function syncRawNumbers() {
  applyRawNumber('outputValueRaw', 'outputValue', 'outputValueMin', 'outputValueMax', amountWanMultiplier)
  applyRawNumber('taxRevenueRaw', 'taxRevenue', 'taxRevenueMin', 'taxRevenueMax', amountWanMultiplier)
  applyRawNumber('rentRaw', 'rent', 'rentMin', 'rentMax', yuanMultiplier)
  applyRawNumber('areaRaw', 'area', 'areaMin', 'areaMax', areaMultiplier)
  applyRawNumber('requiredAreaRaw', 'requiredArea', 'requiredAreaMin', 'requiredAreaMax', areaMultiplier)
  const floor = extractFloor(form.value.requiredAreaRaw)
  if (floor && !form.value.requiredFloor) form.value.requiredFloor = floor
  if (looksLikeSpaceNeed(form.value.requiredAreaRaw) && !form.value.requiredSpaceNote) {
    form.value.requiredSpaceNote = form.value.requiredAreaRaw
  }
  const dormitoryCount = parseIntegerValue(form.value.dormitoryCountRaw)
  if (dormitoryCount !== undefined) {
    form.value.dormitoryCount = dormitoryCount
    form.value.dormitoryCountRaw = String(dormitoryCount)
  }
}

function parseDateTokens(raw) {
  const text = textValue(raw)
  if (!text) return []
  FULL_DATE_TOKEN_PATTERN.lastIndex = 0
  const dates = []
  let match = FULL_DATE_TOKEN_PATTERN.exec(text)
  while (match) {
    let year = Number(match[1])
    if (year < 100) year += 2000
    const month = Number(match[2])
    const day = Number(match[3])
    const date = new Date(year, month - 1, day)
    if (date.getFullYear() === year && date.getMonth() === month - 1 && date.getDate() === day) {
      dates.push(`${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`)
    }
    match = FULL_DATE_TOKEN_PATTERN.exec(text)
  }
  return dates
}

function latestDateText(raw) {
  const dates = parseDateTokens(raw)
  dates.sort()
  return dates[dates.length - 1]
}

function recentFollowDate(row) {
  return latestDateText(row?.customerSituation) || latestDateText(row?.lastFollowTime) || latestDateText(row?.visitDate)
}

function recentFollowSummary(row) {
  return textValue(row?.customerSituation) || row?.visitChannel || '-'
}

function excelDateText(value, XLSX) {
  if (value instanceof Date && !Number.isNaN(value.getTime())) {
    return `${value.getFullYear()}-${String(value.getMonth() + 1).padStart(2, '0')}-${String(value.getDate()).padStart(2, '0')}`
  }
  if (typeof value === 'number' && value > 20000 && value < 80000 && XLSX?.SSF?.parse_date_code) {
    const parsed = XLSX.SSF.parse_date_code(value)
    if (parsed) {
      return `${parsed.y}-${String(parsed.m).padStart(2, '0')}-${String(parsed.d).padStart(2, '0')}`
    }
  }
  return latestDateText(value)
}

function syncVisitFieldsFromRaw(raw = form.value.visitTimeRaw) {
  const latest = latestDateText(raw)
  if (latest) {
    form.value.visitDate = latest
  }
  const count = parseDateTokens(raw).length
  if (count > 0 && !form.value.visitCount) {
    form.value.visitCount = count
  }
}

function prepareBusinessInputs() {
  form.value.outputValueRaw = formatNumber(form.value.outputValue)
  form.value.taxRevenueRaw = formatNumber(form.value.taxRevenue)
  form.value.rentRaw = formatNumber(form.value.rent)
  form.value.areaRaw = formatNumber(form.value.area)
  form.value.requiredAreaRaw = formatNumber(form.value.requiredArea)
  form.value.dormitoryCountRaw = formatNumber(form.value.dormitoryCount)
  form.value.visitTimeRaw = form.value.visitDate
}

function buildCustomerPayload() {
  syncConstellation()
  syncRawNumbers()
  syncVisitFieldsFromRaw()
  const payload = { ...form.value }
  payload.factoryImages = fileList.value.map(f => f.path).filter(Boolean).join(',')
  clearRawPayloadFields(payload)
  return payload
}

function clearRawPayloadFields(payload) {
  payload.outputValueRaw = undefined
  payload.outputValueMin = undefined
  payload.outputValueMax = undefined
  payload.taxRevenueRaw = undefined
  payload.taxRevenueMin = undefined
  payload.taxRevenueMax = undefined
  payload.rentRaw = undefined
  payload.rentMin = undefined
  payload.rentMax = undefined
  payload.areaRaw = undefined
  payload.areaMin = undefined
  payload.areaMax = undefined
  payload.requiredAreaRaw = undefined
  payload.requiredAreaMin = undefined
  payload.requiredAreaMax = undefined
  payload.dormitoryCountRaw = undefined
  payload.visitTimeRaw = undefined
}

function syncConstellation() {
  const constellation = getConstellation(form.value.birthDate)
  if (constellation) {
    form.value.constellation = constellation
  } else if (!form.value.birthDate) {
    form.value.constellation = undefined
  }
}

watch(() => form.value.birthDate, syncConstellation)

/** 查询客户列表 */
function getList() {
  loading.value = true
  listCustomer(queryParams).then(response => {
    customerList.value = response.rows
    total.value = response.total
    loading.value = false
  })
}

/** 查询统计数据 */
function getStatistics() {
  getCustomerStatistics(buildStatisticsQuery()).then(response => {
    statistics.value = response.data || {}
    createByList.value = (statistics.value.salesAgentOptions || []).map(item => ({
      value: item.value,
      label: item.label || item.value
    }))
    nextTick(() => {
      initRegionChart()
      initAreaChart()
      initIndustryChart()
      initProductChart()
    })
  })
}

function buildStatisticsQuery() {
  const result = {}
  Object.entries(queryParams).forEach(([key, value]) => {
    if (key === 'pageNum' || key === 'pageSize' || key === 'followTimeSort') {
      return
    }
    if (value !== undefined && value !== null && value !== '') {
      result[key] = value
    }
  })
  return result
}

/** 搜索按钮操作 */
function handleQuery() {
  queryParams.pageNum = 1
  getList()
  getStatistics()
}

function handleSortChange(column) {
  if (column.prop !== 'lastFollowTime') {
    return
  }
  queryParams.followTimeSort = column.order === 'ascending' ? 'asc' : column.order === 'descending' ? 'desc' : undefined
  handleQuery()
}

/** 重置按钮操作 */
function resetQuery() {
  queryParams.customerName = undefined
  queryParams.contactPerson = undefined
  queryParams.customerStatus = undefined
  queryParams.visitStatus = undefined
  queryParams.intention = undefined
  queryParams.customerCategory = undefined
  queryParams.region = undefined
  queryParams.mainProducts = undefined
  queryParams.industryType = undefined
  queryParams.areaMin = undefined
  queryParams.areaMax = undefined
  queryParams.requiredAreaMin = undefined
  queryParams.requiredAreaMax = undefined
  queryParams.visitChannel = undefined
  queryParams.createBy = undefined
  queryParams.followTimeSort = undefined
  handleQuery()
}

/** 取消按钮 */
function cancel() {
  open.value = false
  reset()
}

/** 图片上传成功 */
function handleUploadSuccess(response, file) {
  if (response.code === 200) {
    fileList.value.push({
      name: file.name,
      url: response.url,
      path: response.fileName
    })
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(response.msg || '上传失败')
  }
}

/** 删除图片 */
function handleRemove(file) {
  const url = file.url
  const index = fileList.value.findIndex(f => f.url === url)
  if (index > -1) {
    fileList.value.splice(index, 1)
  }
}

/** 预览图片 */
function handlePreviewImages(factoryImages, index) {
  previewImages.value = factoryImages.split(',').filter(p => p.trim()).map(p => baseUrl + p.trim())
  previewIndex.value = index
  previewVisible.value = true
}

/** 显示客户详情 */
function handleShowDetail(row) {
  detailData.value = row
  detailVisible.value = true
}

/** 上传前校验 */
function beforeUpload(file) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB!')
    return false
  }
  return true
}

/** 表单重置 */
function reset() {
  form.value = defaultCustomerForm()
  fileList.value = []
}

/** 新增按钮操作 */
function handleAdd() {
  reset()
  open.value = true
  title.value = '添加客户'
}

/** 修改按钮操作 */
function handleUpdate(row) {
  reset()
  const id = row.id
  getCustomer(id).then(response => {
    form.value = { ...defaultCustomerForm(), ...(response.data || {}) }
    prepareBusinessInputs()
    // 将factoryImages字符串转换为fileList数组
    if (form.value.factoryImages) {
      const baseUrl = import.meta.env.VITE_APP_BASE_API
      fileList.value = form.value.factoryImages.split(',').map((path, index) => ({
        name: `图片${index + 1}`,
        url: baseUrl + path,
        path: path
      }))
    }
    open.value = true
    title.value = '修改客户'
  })
}

/** 提交按钮 */
function submitForm() {
  const payload = buildCustomerPayload()

  if (!payload.id) {
    // 新增时,检查企业名称是否已存在
    const query = { customerName: payload.customerName }
    listCustomer(query).then(response => {
      const existingCustomer = response.rows.find(c => c.customerName === payload.customerName)
      if (existingCustomer) {
        // 企业名称已存在,更新现有客户
        payload.id = existingCustomer.id
        updateCustomer(payload).then(() => {
          ElMessage.success('该企业已存在,已更新客户信息')
          open.value = false
          getList()
          getStatistics()
        })
      } else {
        // 企业名称不存在,新增客户
        addCustomer(payload).then(() => {
          ElMessage.success('新增成功')
          open.value = false
          getList()
          getStatistics()
        })
      }
    })
  } else {
    updateCustomer(payload).then(() => {
      ElMessage.success('修改成功')
      open.value = false
      getList()
      getStatistics()
    })
  }
}

/** 删除按钮操作 */
function handleDelete(row) {
  ElMessageBox.confirm('是否确认删除客户名称为"' + row.customerName + '"的数据项?', '警告', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    return delCustomer(row.id)
  }).then(() => {
    getList()
    getStatistics()
    ElMessage.success('删除成功')
  })
}

async function handleClearAllCustomersForTest() {
  try {
    await ElMessageBox.confirm(
      '此操作会删除所有客户、跟进记录及客户台账导入批次/来源记录，仅用于重新导入测试。是否继续？',
      '超级管理员测试清空',
      {
        confirmButtonText: '继续',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    await ElMessageBox.prompt('请输入“清空客户”后继续执行。', '最终确认', {
      confirmButtonText: '确认清空',
      cancelButtonText: '取消',
      inputPattern: /^清空客户$/,
      inputErrorMessage: '请输入：清空客户',
      type: 'error'
    })
    loading.value = true
    const response = await clearAllCustomersForTest()
    const deletedCount = response?.deletedCount ?? response?.data?.deletedCount ?? 0
    getList()
    getStatistics()
    ledgerHistoryQuery.pageNum = 1
    ledgerIssuesQuery.pageNum = 1
    ledgerIssuesQuery.batchId = undefined
    loadLedgerHistory()
    loadLedgerIssues()
    ElMessage.success(`已清空 ${deletedCount} 个客户，可重新导入测试`)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.msg || error?.message || '清空客户失败')
    }
  } finally {
    loading.value = false
  }
}

/** 导出按钮操作 */
function handleExport() {
  const { pageNum, pageSize, ...params } = queryParams
  download('system/customer/export', params, `客户列表_${new Date().getTime()}.xlsx`)
}

function num(value) {
  return Number.isFinite(Number(value)) ? Number(value) : 0
}

function mapEntries(map, limit = 8) {
  return Object.entries(map || {})
    .filter(([, value]) => num(value) > 0)
    .sort((a, b) => num(b[1]) - num(a[1]))
    .slice(0, limit)
    .map(([name, value]) => ({ name, value: num(value) }))
}

function resetLedgerConflictStrategies() {
  ledgerMergeConflictStrategy.value = 'KEEP_MASTER'
  Object.keys(ledgerFieldConflictStrategies).forEach(key => {
    delete ledgerFieldConflictStrategies[key]
  })
}

function selectedLedgerFieldConflictStrategies() {
  return Object.fromEntries(Object.entries(ledgerFieldConflictStrategies).filter(([, value]) => value))
}

function conflictStrategyLabel(value) {
  return ledgerConflictStrategyOptions.find(item => item.value === value)?.label || '保留总表'
}

function issueLevelType(level) {
  if (level === 'error') return 'danger'
  if (level === 'warning') return 'warning'
  return 'info'
}

function batchStatusText(status) {
  const statusMap = {
    committed: '已写入',
    audit_only: '仅审计',
    failed: '失败'
  }
  return statusMap[status] || status || '-'
}

function batchStatusType(status) {
  if (status === 'committed') return 'success'
  if (status === 'audit_only') return 'warning'
  if (status === 'failed') return 'danger'
  return 'info'
}

function handleLedgerImportOpen() {
  ledgerDialogVisible.value = true
  ledgerTab.value = 'import'
  loadLedgerHistory()
}

function handleLedgerFileChange(file) {
  ledgerFile.value = file
  ledgerPreview.value = null
  ledgerCommitResult.value = null
  ledgerActiveStep.value = 0
  resetLedgerConflictStrategies()
}

function handleLedgerFileRemove() {
  ledgerFile.value = null
  ledgerPreview.value = null
  ledgerCommitResult.value = null
  ledgerActiveStep.value = 0
  resetLedgerConflictStrategies()
}

function resetLedgerImport() {
  ledgerFile.value = null
  ledgerPreview.value = null
  ledgerCommitResult.value = null
  ledgerActiveStep.value = 0
  resetLedgerConflictStrategies()
  ledgerUploadRef.value?.clearFiles()
}

async function handleLedgerPreview() {
  if (!ledgerFile.value?.raw) {
    ElMessage.warning('请选择客情台账Excel文件')
    return
  }
  const formData = new FormData()
  formData.append('file', ledgerFile.value.raw)
  ledgerPreviewLoading.value = true
  try {
    const response = await previewCustomerLedgerImport(formData)
    ledgerPreview.value = response.data
    ledgerCommitResult.value = null
    resetLedgerConflictStrategies()
    ledgerActiveStep.value = 1
    ElMessage.success('预览完成')
  } finally {
    ledgerPreviewLoading.value = false
  }
}

async function handleLedgerCommit(auditOnly) {
  if (!ledgerPreview.value?.token) {
    ElMessage.warning('请先完成预览')
    return
  }
  const errorCount = num(ledgerPreview.value.errorCount)
  const warningCount = num(ledgerPreview.value.warningCount)
  const actionText = auditOnly ? '生成审计批次' : '正式写入客户、跟进记录和来源追踪'
  const riskText = errorCount > 0
    ? `当前预览还有 ${errorCount} 个错误、${warningCount} 个警告，异常行会按后端安全规则阻断或记录问题。`
    : `当前预览有 ${warningCount} 个警告。`
  const strategyText = !auditOnly && ledgerHasConflicts.value
    ? `冲突策略：${conflictStrategyLabel(ledgerMergeConflictStrategy.value)}。`
    : ''
  try {
    await ElMessageBox.confirm(`${riskText}${strategyText}确认${actionText}？`, '确认台账导入', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: auditOnly ? 'info' : 'warning'
    })
    ledgerCommitLoading.value = true
    const response = await commitCustomerLedgerImport({
      token: ledgerPreview.value.token,
      auditOnly,
      mergeConflictStrategy: ledgerMergeConflictStrategy.value,
      fieldConflictStrategies: selectedLedgerFieldConflictStrategies(),
      remark: auditOnly ? '前端台账导入审计提交' : '前端台账导入正式写入'
    })
    ledgerCommitResult.value = response.data
    const writeCommitted = ledgerCommitResult.value?.customerWriteEnabled || ledgerCommitResult.value?.status === 'committed'
    ledgerActiveStep.value = auditOnly ? 2 : (writeCommitted ? 3 : 2)
    if (!auditOnly && !writeCommitted) {
      ElMessage.warning(ledgerCommitResult.value?.message || '本次未执行客户写库，请重新预览后再正式写入')
    } else {
      ElMessage.success(auditOnly ? '审计提交完成' : '正式写入完成')
    }
    loadLedgerHistory()
    if (ledgerCommitResult.value?.batchId) {
      ledgerIssuesQuery.batchId = ledgerCommitResult.value.batchId
      ledgerIssuesQuery.pageNum = 1
      loadLedgerIssues()
    }
    if (!auditOnly && writeCommitted) {
      getList()
      getStatistics()
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(error?.message || '台账导入提交失败')
    }
  } finally {
    ledgerCommitLoading.value = false
  }
}

function loadLedgerHistory() {
  ledgerHistoryLoading.value = true
  listCustomerLedgerImportHistory(ledgerHistoryQuery).then(response => {
    ledgerHistoryList.value = response.rows || []
    ledgerHistoryTotal.value = response.total || 0
  }).finally(() => {
    ledgerHistoryLoading.value = false
  })
}

function handleViewLedgerIssues(row) {
  ledgerIssuesQuery.batchId = row.batchId
  ledgerIssuesQuery.pageNum = 1
  ledgerTab.value = 'issues'
  loadLedgerIssues()
}

function handleLedgerIssueQuery() {
  ledgerIssuesQuery.pageNum = 1
  loadLedgerIssues()
}

function resetLedgerIssueQuery() {
  ledgerIssuesQuery.batchId = undefined
  handleLedgerIssueQuery()
}

function loadLedgerIssues() {
  ledgerIssuesLoading.value = true
  listCustomerLedgerImportIssues(ledgerIssuesQuery).then(response => {
    ledgerIssueList.value = response.rows || []
    ledgerIssuesTotal.value = response.total || 0
  }).finally(() => {
    ledgerIssuesLoading.value = false
  })
}

function handleLedgerTabChange(name) {
  if (name === 'history') {
    loadLedgerHistory()
  } else if (name === 'issues') {
    loadLedgerIssues()
  }
}

function handleChangeLogOpen() {
  changeLogVisible.value = true
  changeLogQuery.pageNum = 1
  loadChangeLogs()
}

function buildChangeLogQuery() {
  const query = { ...changeLogQuery }
  if (changeLogDateRange.value && changeLogDateRange.value.length === 2) {
    query['params[beginTime]'] = `${changeLogDateRange.value[0]} 00:00:00`
    query['params[endTime]'] = `${changeLogDateRange.value[1]} 23:59:59`
  }
  if (query.batchId === '') {
    query.batchId = undefined
  }
  return query
}

function loadChangeLogs() {
  changeLogLoading.value = true
  listCustomerChangeLogs(buildChangeLogQuery()).then(response => {
    changeLogList.value = response.rows || []
    changeLogTotal.value = response.total || 0
  }).finally(() => {
    changeLogLoading.value = false
  })
}

function handleChangeLogQuery() {
  changeLogQuery.pageNum = 1
  loadChangeLogs()
}

function resetChangeLogQuery() {
  changeLogQuery.customerName = undefined
  changeLogQuery.operatorName = undefined
  changeLogQuery.changeSource = undefined
  changeLogQuery.changeType = undefined
  changeLogQuery.fieldLabel = undefined
  changeLogQuery.batchId = undefined
  changeLogDateRange.value = []
  handleChangeLogQuery()
}

function changeSourceText(source) {
  const item = changeSourceOptions.find(option => option.value === source)
  return item ? item.label : (source || '-')
}

function changeSourceTagType(source) {
  const typeMap = {
    manual: 'primary',
    normal_import: 'success',
    ledger_import: 'warning',
    claim: 'info',
    release_pool: 'danger',
    transfer: 'info',
    admin_assign: 'primary'
  }
  return typeMap[source] || 'info'
}

function changeTypeText(type) {
  const item = changeTypeOptions.find(option => option.value === type)
  return item ? item.label : (type || '-')
}

function changeTypeTagType(type) {
  const typeMap = {
    create: 'success',
    update: 'warning',
    delete: 'danger'
  }
  return typeMap[type] || 'info'
}

function displayChangeValue(value) {
  return value === 0 || value ? value : '-'
}

function changeLogSourceLocation(row) {
  const parts = []
  if (row.batchId) {
    parts.push(`批次${row.batchId}`)
  }
  if (row.sourceSheet) {
    parts.push(row.sourceSheet)
  }
  if (row.sourceRow) {
    parts.push(`${row.sourceRow}行`)
  }
  return parts.length ? parts.join(' / ') : '-'
}

/** 从Excel导入并填充表单 */
async function handleExcelImport(file) {
  const XLSX = await getXlsx()
  const reader = new FileReader()

  reader.onload = (e) => {
    try {
      const data = new Uint8Array(e.target.result)
      const workbook = XLSX.read(data, { type: 'array' })
      const firstSheet = workbook.Sheets[workbook.SheetNames[0]]
      const jsonData = XLSX.utils.sheet_to_json(firstSheet, { header: 1, defval: '' })

      if (jsonData.length < 2) {
        ElMessage.warning('Excel文件中没有数据')
        return
      }

      const headerIndex = findExcelHeaderIndex(jsonData)
      const headers = jsonData[headerIndex] || []
      const values = jsonData.slice(headerIndex + 1).find(row => (row || []).some(cell => textValue(cell))) || []

      const dataMap = {}
      headers.forEach((header, index) => {
        const key = normalizeExcelHeader(header)
        if (key) dataMap[key] = values[index]
      })

      const status = excelText(dataMap, '状态', '台账状态')
      if (['到访', '非到访', '交付', '签约'].includes(status)) {
        form.value.visitStatus = status
      } else if (status) {
        form.value.customerStatus = status.includes('成交') ? 2 : status.includes('意向') ? 1 : status.includes('潜') ? 0 : form.value.customerStatus
      }

      const visitCount = parseIntegerValue(excelText(dataMap, '到访次数'))
      if (visitCount !== undefined) form.value.visitCount = visitCount

      form.value.customerName = excelText(dataMap, '企业名称', '客户名称', '公司名称') || form.value.customerName
      form.value.contactPerson = excelText(dataMap, '联系人', '联系人姓名') || form.value.contactPerson
      form.value.birthDate = excelDateText(excelValue(dataMap, '出生日期', '出生年月'), XLSX) || excelText(dataMap, '出生日期', '出生年月') || form.value.birthDate
      form.value.constellation = excelText(dataMap, '星座') || form.value.constellation
      syncConstellation()
      form.value.gender = excelText(dataMap, '性别') || form.value.gender
      form.value.contactPhone = excelText(dataMap, '联系电话', '电话', '手机号') || form.value.contactPhone
      const legacyCategory = excelText(dataMap, '意向(意向度ABCD)', '意向（意向度ABCD）')
      form.value.intention = excelText(dataMap, '意向', '意向度') || form.value.intention
      form.value.region = excelText(dataMap, '区域', '所在区域') || form.value.region
      form.value.landCategory = excelText(dataMap, '土地类别') || form.value.landCategory
      form.value.landSupplyPark = excelText(dataMap, '供地/产业园') || form.value.landSupplyPark
      form.value.companyAddress = excelText(dataMap, '企业地址', '公司地址') || form.value.companyAddress
      form.value.industryType = excelText(dataMap, '行业代码/类别', '行业类别', '行业类型', '行业') || form.value.industryType
      form.value.mainProducts = excelText(dataMap, '主营产品') || form.value.mainProducts
      form.value.outputValueRaw = excelText(dataMap, '上年产值/万', '产值/万') || form.value.outputValueRaw
      form.value.taxRevenueRaw = excelText(dataMap, '上年税收/万', '税收/万') || form.value.taxRevenueRaw
      const registeredCapital = parseNumericRange(excelText(dataMap, '注册金/万', '注册金(万)', '注册金万元'), amountWanMultiplier(excelText(dataMap, '注册金/万', '注册金(万)', '注册金万元')))
      if (registeredCapital) form.value.registeredCapital = registeredCapital.value
      form.value.siteNature = excelText(dataMap, '场地性质') || form.value.siteNature
      form.value.rentRaw = excelText(dataMap, '租金/元', '租金(元)', '租金元') || form.value.rentRaw
      form.value.areaRaw = excelText(dataMap, '面积㎡', '面积/㎡', '面积平米') || form.value.areaRaw
      form.value.painPoints = excelText(dataMap, '企业痛点') || form.value.painPoints
      form.value.dealResistance = excelText(dataMap, '成交抗性') || form.value.dealResistance
      form.value.requiredAreaRaw = excelText(dataMap, '需求面积/㎡', '需求面积㎡', '需求面积平米') || form.value.requiredAreaRaw
      form.value.requiredSpaceNote = excelText(dataMap, '需求备注', '空间诉求', '空间诉求备注') || form.value.requiredSpaceNote
      form.value.requiredLayout = excelText(dataMap, '需求户型', '需求布局') || form.value.requiredLayout
      form.value.dormitoryCountRaw = excelText(dataMap, '宿舍数量') || form.value.dormitoryCountRaw
      const parkingSpaces = parseIntegerValue(excelText(dataMap, '车位', '停车位', '停车位数'))
      if (parkingSpaces !== undefined) form.value.parkingSpaces = parkingSpaces
      const visitDateValue = excelValue(dataMap, '到访日期')
      const visitTimeValue = excelValue(dataMap, '拜访时间', '上次拜访时间')
      form.value.visitDate = excelDateText(visitDateValue, XLSX) || excelDateText(visitTimeValue, XLSX) || form.value.visitDate
      const visitDateRaw = excelText(dataMap, '到访日期')
      const visitTimeRaw = excelText(dataMap, '拜访时间', '上次拜访时间')
      form.value.visitTimeRaw = visitTimeRaw || visitDateRaw || form.value.visitTimeRaw
      syncVisitFieldsFromRaw(visitTimeRaw || visitDateRaw)
      form.value.visitChannel = excelText(dataMap, '到访渠道', '渠道') || form.value.visitChannel
      form.value.customerSituation = excelText(dataMap, '客情', '客情概览') || form.value.customerSituation
      form.value.customerCategory = excelText(dataMap, '客户分类', '客户类别') || legacyCategory || form.value.customerCategory
      form.value.ownerName = excelText(dataMap, '归属人员', '归属人') || form.value.ownerName
      form.value.follower = excelText(dataMap, '跟单员') || form.value.follower
      form.value.remark = excelText(dataMap, '备注') || form.value.remark

      syncRawNumbers()

      ElMessage.success('Excel数据已导入到表单,请检查并修改')

      // 清空上传组件
      if (uploadRef.value) {
        uploadRef.value.clearFiles()
      }
    } catch (error) {
      ElMessage.error('Excel文件解析失败: ' + error.message)
    }
  }

  reader.readAsArrayBuffer(file.raw)
}

const PIE_COLORS = ['#2563EB', '#10B981', '#F59E0B', '#EF4444', '#8B5CF6', '#06B6D4', '#EC4899', '#F97316']
const MUTED_PIE_COLOR = '#94A3B8'
const EMPTY_PIE_COLOR = '#CBD5E1'

function compactPieData(rows = [], limit = 10, colors = PIE_COLORS) {
  const merged = new Map()
  rows.forEach(item => {
    const name = String(item.name || '').trim() || '未填写'
    const value = Number(item.value || 0)
    if (value > 0) {
      merged.set(name, (merged.get(name) || 0) + value)
    }
  })

  const normalized = Array.from(merged, ([name, value]) => ({ name, value }))
    .sort((a, b) => b.value - a.value)

  const topRows = normalized.slice(0, limit)
  const otherValue = normalized.slice(limit).reduce((sum, item) => sum + item.value, 0)
  const data = otherValue > 0 ? [...topRows, { name: '其他', value: otherValue }] : topRows

  return data.map((item, i) => {
    const color = item.name === '未填写' || item.name === '未设置'
      ? EMPTY_PIE_COLOR
      : item.name === '其他'
        ? MUTED_PIE_COLOR
        : colors[i % colors.length]
    return { ...item, itemStyle: { color } }
  })
}

function truncateChartName(name, length = 12) {
  if (!name) return ''
  return name.length > length ? `${name.slice(0, length)}...` : name
}

function pieOption(data, colors = PIE_COLORS) {
  const hasData = data.length > 0
  const total = data.reduce((sum, item) => sum + Number(item.value || 0), 0)
  return {
    color: colors,
    title: hasData ? {
      text: total.toLocaleString(),
      subtext: '合计',
      left: 'center',
      top: '35%',
      textAlign: 'center',
      textStyle: {
        fontSize: 20,
        fontWeight: 700,
        color: '#0F172A'
      },
      subtextStyle: {
        fontSize: 12,
        color: '#64748B'
      }
    } : undefined,
    tooltip: {
      trigger: 'item',
      formatter: params => `${params.name}: ${params.value}家 (${params.percent}%)`
    },
    legend: {
      type: 'scroll',
      orient: 'horizontal',
      left: 16,
      right: 16,
      bottom: 0,
      itemWidth: 10,
      itemHeight: 10,
      itemGap: 12,
      pageIconSize: 10,
      textStyle: { fontSize: 12, color: '#64748B' },
      formatter: name => truncateChartName(name)
    },
    series: [{
      type: 'pie',
      radius: ['42%', '66%'],
      center: ['50%', '43%'],
      avoidLabelOverlap: true,
      minShowLabelAngle: 8,
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 3 },
      label: {
        show: hasData,
        formatter: params => params.percent >= 3 ? `${truncateChartName(params.name, 8)}\n${params.percent}%` : '',
        fontSize: 12,
        lineHeight: 16,
        color: '#334155'
      },
      labelLine: {
        show: hasData,
        length: 12,
        length2: 8
      },
      labelLayout: { hideOverlap: true },
      emphasis: { label: { fontSize: 13, fontWeight: 'bold' }, itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.15)' } },
      data: hasData ? data : [{ value: 0, name: '暂无数据', itemStyle: { color: '#E2E8F0' } }]
    }]
  }
}

/** 初始化区域分布饼图 */
async function initRegionChart() {
  await ensureEcharts()
  if (!regionChartRef.value) return
  if (regionChart) regionChart.dispose()
  regionChart = echarts.init(regionChartRef.value)

  const data = compactPieData(statistics.value.regionDistribution, 10, PIE_COLORS)
  regionChart.setOption(pieOption(data, PIE_COLORS))
}

const AREA_COLORS = ['#06B6D4', '#2563EB', '#8B5CF6', '#F59E0B', '#EF4444', '#10B981']

/** 初始化面积分布饼图 */
async function initAreaChart() {
  await ensureEcharts()
  if (!areaChartRef.value) return
  if (areaChart) areaChart.dispose()
  areaChart = echarts.init(areaChartRef.value)

  const data = compactPieData(statistics.value.areaDistribution, 10, AREA_COLORS)
  areaChart.setOption(pieOption(data, AREA_COLORS))
}

const INDUSTRY_COLORS = ['#10B981', '#F59E0B', '#EF4444', '#8B5CF6', '#06B6D4', '#EC4899', '#F97316', '#2563EB']

/** 初始化行业类型分布饼图 */
async function initIndustryChart() {
  await ensureEcharts()
  if (!industryChartRef.value) return
  if (industryChart) industryChart.dispose()
  industryChart = echarts.init(industryChartRef.value)

  const data = compactPieData(statistics.value.industryDistribution, 10, INDUSTRY_COLORS)
  industryChart.setOption(pieOption(data, INDUSTRY_COLORS))
}

const PRODUCT_COLORS = ['#EC4899', '#8B5CF6', '#06B6D4', '#10B981', '#F59E0B', '#EF4444', '#2563EB', '#F97316']

/** 初始化主营产品分布饼图 */
async function initProductChart() {
  await ensureEcharts()
  if (!productChartRef.value) return
  if (productChart) productChart.dispose()
  productChart = echarts.init(productChartRef.value)

  const data = compactPieData(statistics.value.mainProductDistribution, 10, PRODUCT_COLORS)
  productChart.setOption(pieOption(data, PRODUCT_COLORS))
}

// 页面加载时执行
const resizeHandler = () => {
  regionChart?.resize()
  areaChart?.resize()
  industryChart?.resize()
  productChart?.resize()
}
watch(analyticsExpanded, expanded => {
  if (expanded) nextTick(resizeHandler)
})
onMounted(() => {
  getList()
  getStatistics()
  window.addEventListener('resize', resizeHandler)
})
onUnmounted(() => {
  regionChart?.dispose()
  areaChart?.dispose()
  industryChart?.dispose()
  productChart?.dispose()
  window.removeEventListener('resize', resizeHandler)
})
</script>

<style scoped>
.mb20 {
  margin-bottom: 16px;
}
.stat-card {
  text-align: center;
  padding: 8px 0;
}
.stat-value {
  font-family: 'Poppins', sans-serif;
  font-size: 28px;
  font-weight: 700;
  color: var(--brand-primary, #2563EB);
}
.stat-label {
  font-size: 13px;
  color: var(--text-secondary, #64748B);
  margin-top: 6px;
}
.chart-card {
  border-radius: 14px;
  border: 1px solid var(--card-border, rgba(226, 232, 240, 0.6));
  box-shadow: 0 1px 3px rgba(0,0,0,0.04);
}
.chart-title {
  font-family: 'Poppins', 'PingFang SC', sans-serif;
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary, #0F172A);
}
.chart-container {
  width: 100%;
  height: 320px;
}
.range-filter {
  display: inline-grid;
  grid-template-columns: 96px 16px 96px;
  align-items: center;
}
.range-filter :deep(.el-input-number) {
  width: 96px;
}
.range-filter-separator {
  color: #94a3b8;
  text-align: center;
}
.customer-form-import {
  padding: 0 0 12px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 14px;
}
.customer-form-tip {
  margin-left: 10px;
  color: #64748b;
  font-size: 12px;
}
.customer-form-section {
  padding: 14px 0 4px;
  border-bottom: 1px solid #eef2f7;
}
.customer-form-section:last-child {
  border-bottom: 0;
}
.customer-form-section-title {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  margin: 0 0 12px;
}
.customer-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 18px;
}
.customer-form-full {
  grid-column: 1 / -1;
}
.customer-form :deep(.el-select),
.customer-form :deep(.el-input-number),
.customer-form :deep(.el-date-editor.el-input),
.customer-form :deep(.el-date-editor.el-input__wrapper) {
  width: 100%;
}
.customer-form :deep(.el-form-item) {
  margin-bottom: 16px;
}
.customer-form :deep(.el-textarea__inner) {
  line-height: 1.6;
}
.customer-detail-dialog :deep(.el-dialog__body) {
  max-height: calc(100vh - 180px);
  overflow-y: auto;
}
.customer-detail-descriptions :deep(.el-descriptions__label) {
  width: 124px;
}
.customer-detail-text {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
}
.customer-detail-long-text {
  max-height: 260px;
  overflow-y: auto;
}
.customer-detail-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.customer-detail-image {
  width: 56px;
  height: 56px;
  border-radius: 4px;
  cursor: pointer;
}
.ledger-steps {
  margin-bottom: 12px;
}
.ledger-tabs {
  min-height: 520px;
}
.ledger-upload-row {
  display: grid;
  grid-template-columns: minmax(320px, 1fr) 300px;
  gap: 16px;
  align-items: stretch;
}
.ledger-upload {
  width: 100%;
}
.ledger-upload-side {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 14px;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  min-height: 180px;
}
.ledger-file-name {
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  word-break: break-all;
}
.ledger-file-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 12px 0;
}
.ledger-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.ledger-metric-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
  margin: 14px 0;
}
.ledger-metric {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 10px 12px;
  background: #fff;
  min-width: 0;
}
.ledger-metric-value {
  font-size: 20px;
  font-weight: 700;
  color: #0f172a;
  line-height: 1.2;
  word-break: break-word;
}
.ledger-metric-label {
  margin-top: 4px;
  font-size: 12px;
  color: #64748b;
}
.ledger-summary-row {
  margin-bottom: 12px;
}
.ledger-section.ledger-conflict-section {
  border-color: #f59e0b;
}
.ledger-conflict-alert {
  margin-bottom: 10px;
}
.ledger-conflict-radio {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}
.ledger-section {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 12px;
  background: #fff;
  margin-bottom: 12px;
}
.ledger-section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #0f172a;
  margin-bottom: 10px;
}
.ledger-issue-filter {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}
.ledger-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.ledger-result {
  flex: 1;
  min-width: 0;
  color: #475569;
  text-align: left;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.ledger-footer-actions {
  display: flex;
  gap: 8px;
}
.change-log-dialog :deep(.el-dialog__body) {
  max-height: calc(100vh - 170px);
  overflow: hidden;
}
.change-log-filter {
  margin-bottom: 8px;
}
.change-log-value {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  vertical-align: bottom;
  white-space: nowrap;
}

@media (max-width: 768px) {
  .stat-value { font-size: 22px; }
  .stat-label { font-size: 12px; }
  .chart-container { height: 240px; }
  .chart-card { border-radius: 10px; }
  .customer-form-grid { grid-template-columns: 1fr; }
  .customer-form-dialog :deep(.el-dialog) { width: calc(100vw - 24px) !important; }
  .ledger-upload-row { grid-template-columns: 1fr; }
  .ledger-metric-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .ledger-footer { align-items: stretch; flex-direction: column; }
  .ledger-footer-actions { justify-content: flex-end; flex-wrap: wrap; }
  .ledger-result { white-space: normal; }
  .change-log-dialog :deep(.el-dialog) { width: calc(100vw - 24px) !important; }
}

@media (min-width: 769px) and (max-width: 1024px) {
  .stat-value { font-size: 24px; }
  .chart-container { height: 280px; }
  .ledger-metric-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
</style>

<style scoped>
.app-container {
  --customer-violet: #7146f5;
  --customer-text: #172033;
  --customer-muted: #718096;
  --customer-line: #e8ecf3;
  padding: 26px 28px 40px;
}

.customer-page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 18px;
}

.customer-page-header h1,
.customer-page-header p {
  margin: 0;
}

.customer-page-kicker {
  margin-bottom: 5px !important;
  color: #9985dc;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.12em;
}

.customer-page-header h1 {
  color: var(--customer-text);
  font-size: 28px;
  line-height: 1.25;
  letter-spacing: -0.035em;
}

.customer-page-header > div > p:last-child {
  margin-top: 8px;
  color: var(--customer-muted);
  font-size: 13px;
}

.customer-header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.customer-header-actions :deep(.el-button) {
  min-height: 38px;
  margin: 0;
  border-radius: 10px;
  font-weight: 650;
}

.customer-header-actions :deep(.el-button--primary) {
  border-color: var(--customer-violet) !important;
  background: var(--customer-violet) !important;
}

.customer-stats-row :deep(.el-card) {
  border: 1px solid var(--customer-line);
  border-radius: 14px;
  box-shadow: 0 4px 15px rgba(33, 38, 56, 0.035);
}

.customer-stats-row :deep(.el-card__body) {
  padding: 14px 18px;
}

.customer-stats-row .stat-card {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  padding: 0;
  text-align: left;
}

.customer-stats-row .stat-value {
  order: 2;
  color: var(--customer-text);
  font-size: 23px;
}

.customer-stats-row .stat-label {
  order: 1;
  margin: 0;
  color: var(--customer-muted);
  font-size: 12px;
}

.customer-chart-row :deep(.el-card) {
  border: 1px solid var(--customer-line);
  border-radius: 15px;
  box-shadow: 0 5px 18px rgba(33, 38, 56, 0.04);
}

.customer-chart-row :deep(.el-card__header) {
  padding: 15px 18px;
  border-bottom-color: #eef1f6;
}

.customer-filter-card {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px 16px;
  margin-bottom: 14px;
  padding: 18px;
  border: 1px solid var(--customer-line);
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 4px 16px rgba(33, 38, 56, 0.03);
}

.customer-filter-card :deep(.el-form-item) {
  display: flex;
  min-width: 0;
  margin: 0;
}

.customer-filter-card :deep(.el-form-item__label) {
  flex: 0 0 auto;
  padding-right: 9px;
  color: #566176;
  font-size: 12px;
  font-weight: 650;
}

.customer-filter-card :deep(.el-form-item__content) {
  min-width: 0;
}

.customer-filter-card :deep(.el-input),
.customer-filter-card :deep(.el-select),
.customer-filter-card :deep(.el-input-number) {
  width: 100%;
}

.customer-filter-card :deep(.el-input__wrapper),
.customer-filter-card :deep(.el-select__wrapper) {
  min-height: 36px;
  border-radius: 9px;
  box-shadow: 0 0 0 1px #e4e8ef inset;
}

.customer-filter-card :deep(.el-button--primary) {
  border-color: var(--customer-violet) !important;
  background: var(--customer-violet) !important;
}

.customer-filter-card :deep(.el-button.is-link) {
  border: 0 !important;
  color: var(--customer-violet) !important;
  background: transparent !important;
  box-shadow: none !important;
}

.customer-filter-card :deep(.el-form-item:last-child) {
  align-items: center;
  justify-content: flex-end;
}

.customer-filter-card :deep(.el-form-item:last-child .el-form-item__content) {
  justify-content: flex-end;
}

.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(2)),
.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(4)),
.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(5)),
.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(6)),
.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(8)),
.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(10)),
.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(11)),
.customer-filter-card:not(.show-advanced) :deep(.el-form-item:nth-child(12)) {
  display: none;
}

.customer-toolbar {
  display: flex;
  align-items: center;
  min-height: 40px;
  margin-bottom: 8px;
}

.customer-toolbar :deep(.el-col) {
  flex: 0 0 auto;
  max-width: none;
}

.customer-toolbar :deep(.el-button) {
  margin: 0;
  border-radius: 9px;
}

.customer-list-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  margin-top: 2px;
  border-bottom: 1px solid var(--customer-line);
}

.customer-status-tabs {
  display: flex;
  align-items: center;
  gap: 25px;
  overflow-x: auto;
}

.customer-status-tabs button {
  position: relative;
  flex: none;
  padding: 11px 0 12px;
  border: 0;
  color: #657188;
  background: transparent;
  font-size: 12px;
  font-weight: 650;
  cursor: pointer;
}

.customer-status-tabs button span {
  margin-left: 3px;
  color: #9da6b5;
  font-size: 10px;
}

.customer-status-tabs button::after {
  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;
  height: 2px;
  border-radius: 2px;
  background: var(--customer-violet);
  content: '';
  opacity: 0;
}

.customer-status-tabs button.active { color: var(--customer-violet); }
.customer-status-tabs button.active::after { opacity: 1; }

.customer-view-switch {
  display: flex;
  flex: 0 0 auto;
  gap: 3px;
  padding: 3px;
  border-radius: 9px;
  background: #f2f4f8;
}

.customer-view-switch button {
  min-height: 28px;
  padding: 0 10px;
  border: 0;
  border-radius: 7px;
  color: #788396;
  background: transparent;
  font-size: 11px;
  font-weight: 650;
  cursor: pointer;
}

.customer-view-switch button.active {
  color: var(--customer-violet);
  background: #fff;
  box-shadow: 0 2px 6px rgba(31, 39, 57, 0.08);
}

.customer-table {
  overflow: hidden;
  border: 1px solid var(--customer-line);
  border-top: 0;
  border-radius: 0 0 15px 15px;
  background: #fff;
}

.customer-table :deep(.el-table__inner-wrapper::before) {
  display: none;
}

.customer-table :deep(th.el-table__cell) {
  height: 43px;
  color: #667187;
  background: #fafbfe;
  font-size: 11px;
  font-weight: 700;
}

.customer-table :deep(td.el-table__cell) {
  height: 62px;
  border-bottom-color: #edf0f5;
}

.customer-table :deep(.cell) {
  line-height: 1.35;
}

.customer-name-cell {
  display: flex;
  width: 100%;
  min-width: 0;
  align-items: center;
  gap: 10px;
  padding: 0;
  border: 0;
  color: inherit;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.customer-name-icon {
  display: grid;
  flex: 0 0 auto;
  width: 34px;
  height: 34px;
  place-items: center;
  border-radius: 10px;
  color: var(--customer-violet);
  background: #f0ebff;
  font-size: 17px;
}

.customer-name-cell > span:last-child,
.customer-contact-cell,
.customer-secondary-cell {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 4px;
}

.customer-name-cell strong,
.customer-contact-cell strong,
.customer-secondary-cell strong {
  overflow: hidden;
  color: var(--customer-text);
  font-size: 12px;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.customer-name-cell small,
.customer-contact-cell span,
.customer-secondary-cell span {
  overflow: hidden;
  color: #8993a4;
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.customer-owner-cell {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #596579;
  font-size: 11px;
}

.customer-compact-table :deep(.el-tag) {
  border-radius: 7px;
  font-size: 10px;
}

.customer-compact-table :deep(.el-button--primary:not(.is-link)) {
  border-color: var(--customer-violet);
  border-radius: 8px;
  background: var(--customer-violet);
}

.customer-pagination {
  margin-top: 8px;
  padding: 12px 4px 4px;
}

html.dark .customer-page-header h1,
html.dark .customer-stats-row .stat-value,
html.dark .customer-name-cell strong,
html.dark .customer-contact-cell strong,
html.dark .customer-secondary-cell strong {
  color: #eef2ff;
}

html.dark .customer-filter-card,
html.dark .customer-table,
html.dark .customer-view-switch button.active {
  background: #182030;
}

html.dark .customer-filter-card,
html.dark .customer-table,
html.dark .customer-stats-row :deep(.el-card) {
  border-color: #2c3548;
}

@media (max-width: 1100px) {
  .customer-filter-card { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .customer-stats-row :deep(.el-col) { flex: 0 0 50%; max-width: 50%; margin-bottom: 10px; }
}

@media (max-width: 768px) {
  .app-container { padding: 18px 14px 32px; }
  .customer-page-header { flex-direction: column; }
  .customer-page-header h1 { font-size: 25px; }
  .customer-header-actions { width: 100%; }
  .customer-header-actions :deep(.el-button) { flex: 1; }
  .customer-stats-row :deep(.el-card__body) { padding: 12px; }
  .customer-stats-row :deep(.el-col) { flex: 0 0 50% !important; max-width: 50% !important; }
  .customer-stats-row .stat-card { align-items: flex-start; flex-direction: column; gap: 5px; }
  .customer-stats-row .stat-value { order: 1; font-size: 21px; }
  .customer-stats-row .stat-label { order: 2; }
  .customer-filter-card { grid-template-columns: 1fr; padding: 14px; }
  .customer-filter-card :deep(.el-form-item:last-child),
  .customer-filter-card :deep(.el-form-item:last-child .el-form-item__content) { justify-content: flex-start; }
  .customer-toolbar { overflow-x: auto; flex-wrap: nowrap; }
  .customer-toolbar :deep(.el-row) { flex-wrap: nowrap; }
  .customer-list-heading { align-items: flex-start; flex-direction: column; gap: 8px; padding-bottom: 8px; }
  .customer-status-tabs { width: 100%; gap: 18px; }
  .customer-view-switch { align-self: flex-end; }
  .customer-chart-row :deep(.el-col) { max-width: 100%; flex: 0 0 100%; margin-bottom: 12px; }
}
</style>
