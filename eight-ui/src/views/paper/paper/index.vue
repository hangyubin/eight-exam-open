<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="试卷编号" prop="id">
        <el-input
          v-model="queryParams.id"
          placeholder="请输入试卷编号"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="名称" prop="paperName">
        <el-input
          v-model="queryParams.paperName"
          placeholder="请输入名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="审核状态" prop="auditStatus">
        <el-select v-model="queryParams.auditStatus" placeholder="审核状态" clearable style="width: 140px">
          <el-option
            v-for="dict in dict.type.paper_audit"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          ></el-option>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['paper:paper:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-popover
          ref="popover"
          placement="bottom"
          trigger="hover">
          <div style="text-align: right; margin: 0">
            <el-button type="primary" plain size="mini"  @click="handleAddPaper('dynamics')">动态组卷</el-button>
            <el-button type="primary" plain size="mini" @click="handleAddPaper('random')">抽题组卷</el-button>
            <el-button type="primary" plain size="mini" @click="handleAddPaper('artificial')">手动组卷</el-button>
          </div>
        </el-popover>
        <el-button  type="primary" plain icon="el-icon-plus" size="mini" v-popover:popover>新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" icon="el-icon-question" size="mini" class="guide-btn" @click="guideVisible = true">组卷说明</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['paper:paper:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['paper:paper:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          :disabled="single"
          @click="handleExport"
          v-hasPermi="['paper:paper:export']"
        >导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="primary"
          icon="el-icon-collection-tags"
          size="mini"
          @click="goFrontHall"
        >前台大厅</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="paperList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="试卷编号" align="center" prop="id" />
      <el-table-column label="名称" align="center" prop="paperName" />
      <el-table-column label="开始时间" align="center" prop="beginTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.beginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="结束时间" align="center" prop="endTime" width="180">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.endTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="时长分钟" align="center" prop="duration" />
      <el-table-column label="总分" align="center" prop="paperScore" />
      <el-table-column label="试卷类型" align="center" prop="paperType">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_type" :value="scope.row.paperType"/>
        </template>
      </el-table-column>
      <el-table-column label="组卷类型" align="center" prop="compose_type">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_compose" :value="scope.row.composeType"/>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="审核状态" align="center" prop="auditStatus" width="100">
        <template slot-scope="scope">
          <el-tooltip
            v-if="scope.row.auditStatus=='2' && scope.row.auditRemark"
            :content="scope.row.auditRemark"
            placement="top"
          >
            <dict-tag :options="dict.type.paper_audit" :value="scope.row.auditStatus"/>
          </el-tooltip>
          <dict-tag v-else :options="dict.type.paper_audit" :value="scope.row.auditStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button v-if="scope.row.status!='1'&&scope.row.status!='2'"
            size="mini"
            type="text"
            icon="el-icon-circle-check"
            :disabled="scope.row.auditStatus!='1'"
            :title="scope.row.auditStatus!='1' ? '试卷未通过审题审核' : ''"
            @click="changeStatus(scope.row,'1')"
            v-hasPermi="['paper:paper:remove']"
          >发布</el-button>
          <el-button v-if="scope.row.status=='1'"
            size="mini"
            type="text"
            icon="el-icon-circle-close"
            @click="changeStatus(scope.row,'2')"
            v-hasPermi="['paper:paper:remove']"
          >取消</el-button>
          <el-button v-if="scope.row.status=='0'&&scope.row.auditStatus=='0'"
            size="mini"
            type="text"
            icon="el-icon-finished"
            @click="handleAudit(scope.row)"
            v-hasPermi="['paper:paper:audit']"
          >审核</el-button>
          <el-button v-if="scope.row.status!='1'&&scope.row.status!='2'"
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['paper:paper:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-copy-document"
            @click="copyPaper(scope.row)"
            v-hasPermi="['paper:paper:copy']"
          >复制</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 添加或修改考试试卷对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="90%" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="考试部门" prop="deptList">
              <treeselect v-model="form.deptList" prop="deptList" :options="deptOptions" :multiple="true" :normalizer="normalizer" placeholder="请选择考试部门" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="24">
            <el-form-item label="名称" prop="paperName" required>
              <el-input v-model="form.paperName" placeholder="请输入名称" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="5">
            <el-form-item label="类型" prop="paperType" required>
            <el-select v-model="form.paperType" placeholder="请选择类型">
              <el-option
                v-for="dict in dict.type.paper_type"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              ></el-option>
            </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="5">
            <el-form-item label="时长(分钟)" prop="duration">
              <el-input-number v-model="form.duration" :min="1"  placeholder="请输入时长"  required/>
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="总分" prop="paperScore">
              {{form.paperScore}}
            </el-form-item>
          </el-col>
        </el-row>
        <el-row v-if="form.paperType==0||form.paperType==1">
          <el-col :span="8">
            <el-form-item label="开始时间" prop="beginTime">
              <el-date-picker clearable
                v-model="form.beginTime"
                type="datetime"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="请选择开始时间">
              </el-date-picker>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="结束时间" prop="endTime">
              <el-date-picker clearable
                v-model="form.endTime"
                type="datetime"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="请选择结束时间">
              </el-date-picker>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :key="index"  v-for="(group,index) in form.groups">
          <el-row>
            <el-col :span="24">
              <el-form-item :label="'大题'+(index+1)+'：'" >
                <el-input v-model="group.groupName" placeholder="标题" class="question-option-content-input" required/>
                <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="questionAdd(index)">添加题目</el-button>
                <el-button type="danger" plain icon="el-icon-delete" size="mini" @click="groupRemove(index)">删除</el-button>
                <el-input-number v-model="group.defaultScore" :min="0.0"  placeholder="默认分值" @change="changeDefaultScore(index)" style="margin-left:20px" required/>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row >
            <el-form-item :label="'题目'+(questonIndex+1)+'：'" :key="questonIndex" v-for="(question,questonIndex) in group.questions" >
              <el-col :span="20">
                <QuestionInfo :questionType="question.questionType" :question="question"/>
              </el-col>
              <el-col :span="4">
                <el-input-number v-model="question.score" @change="changeQuestionScore()" :min="0.0" required/>
                <el-button type="danger" plain size="mini" @click="questionRemove(group.questions,questonIndex)">删除</el-button>
              </el-col>
            </el-form-item>
          </el-row>
        </el-row>
        <el-row>
          <el-col :span="24">
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
        <el-button type="success" @click="groupAdd">添加大题</el-button>
      </div>
    </el-dialog>
    <el-dialog title="选择试题" :visible.sync="openQuestion" width="80%" append-to-body>
      <el-col :span="20" :xs="24">
        <el-form :model="queryQuestionParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
          <el-form-item label="标题" prop="title">
            <el-input
              v-model="queryQuestionParams.title"
              placeholder="标题"
              clearable
              @keyup.enter.native="handleQuery"
            />
          </el-form-item>
          <el-form-item label="题型" prop="questionType">
            <el-select  v-model="queryQuestionParams.questionType" placeholder="请选择题型" clearable>
              <el-option
                v-for="dict in dict.type.question_type"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              ></el-option>
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuestionQuery">搜索</el-button>
            <el-button icon="el-icon-refresh" size="mini" @click="resetQuestionQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </el-col>
      <el-table ref="questionTable" v-loading="loading" :data="questionList" @select="handleSelectionQuestionChange">
          <el-table-column type="selection" width="55" align="center"/>
          <el-table-column label="标题" align="center" prop="title" :show-overflow-tooltip="true"/>
          <el-table-column label="最新版本号" align="center" prop="versionNo" />
          <el-table-column label="所属机构" align="center" prop="deptName" />
          <el-table-column label="题型" align="center" prop="questionTypeName" />
          <el-table-column label="题库" align="center" prop="repoName" />
          <el-table-column label="章节" align="center" prop="sectionName" />
          <el-table-column label="难度" align="center" prop="level">
            <template slot-scope="scope">
              <dict-tag :options="dict.type.question_level" :value="scope.row.level"/>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" align="center" prop="createTime" width="200">
          <template slot-scope="scope">
            <span>{{ parseTime(scope.row.createTime) }}</span>
          </template>
        </el-table-column>
        </el-table>
      <pagination
        v-show="totalQuestion>0"
        :total="totalQuestion"
        :page.sync="queryQuestionParams.pageNum"
        :limit.sync="queryQuestionParams.pageSize"
        @pagination="getQuestionList"
      />
    </el-dialog>
    <el-dialog :visible.sync="openUser" width="60%" append-to-body>
      <el-col :span="20" :xs="24">
        <el-form :model="queryUserParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
          <el-form-item label="姓名" prop="userName">
            <el-input
              v-model="queryUserParams.userName"
              placeholder="姓名"
              clearable
              @keyup.enter.native="handleUserQuery"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="el-icon-search" size="mini" @click="handleUserQuery">搜索</el-button>
            <el-button icon="el-icon-refresh" size="mini" @click="resetUserQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </el-col>
      <el-table  ref="userTable"  v-loading="loading" :data="userList" @select="handleSelectioUserChange">
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column label="用户编号" align="center" key="userId" prop="userId" />
          <el-table-column label="用户名称" align="center" key="userName" prop="userName" :show-overflow-tooltip="true" />
          <el-table-column label="用户昵称" align="center" key="nickName" prop="nickName" :show-overflow-tooltip="true" />
          <el-table-column label="部门" align="center" key="deptName" prop="dept.deptName" :show-overflow-tooltip="true" />
          <el-table-column label="手机号码" align="center" key="phonenumber" prop="phonenumber" width="120" />
        </el-table>
        <pagination
        v-show="totalUser>0"
        :total="totalUser"
        :page.sync="queryUserParams.pageNum"
        :limit.sync="queryUserParams.pageSize"
        @pagination="getUserList"
      />
    </el-dialog>
    <!-- 试卷审核对话框 -->
    <el-dialog title="试卷审核" :visible.sync="auditOpen" width="500px" append-to-body>
      <el-form ref="auditForm" :model="auditForm" :rules="auditRules" label-width="80px">
        <el-form-item label="试卷名称">
          <span>{{ auditForm.paperName }}</span>
        </el-form-item>
        <el-form-item label="审核结果" prop="auditStatus">
          <el-radio-group v-model="auditForm.auditStatus" @change="handleAuditTypeChange">
            <el-radio label="1">通过</el-radio>
            <el-radio label="2">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见" prop="auditRemark">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            :placeholder="auditForm.auditStatus=='2' ? '请输入驳回原因（必填）' : '选填'"
          />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitAudit">确 定</el-button>
        <el-button @click="auditOpen = false">取 消</el-button>
      </div>
    </el-dialog>
    <el-dialog
      title="导出结果"
      :visible.sync="exportDialogVisible"
      width="40%">
      <span v-html="exportResult"></span>
      <span slot="footer" class="dialog-footer">
        <el-button type="primary" @click="exportDialogVisible = false">确 定</el-button>
      </span>
    </el-dialog>
    <!-- 组卷说明弹窗 -->
    <el-dialog title="组卷与考试流程说明" :visible.sync="guideVisible" width="640px" append-to-body>
      <div class="guide-content">
        <div class="guide-step">
          <div class="step-no">1</div>
          <div class="step-body">
            <div class="step-title">准备题库与章节</div>
            <div class="step-desc">在「题库管理」建立题库（如：执业医师）及其章节结构；在「试题管理」录入或批量导入试题，支持单选、多选、填空、名词解释、简答、病例分析、论述、B1配伍、A3/A4、判断、影像等题型。</div>
          </div>
        </div>
        <div class="guide-step">
          <div class="step-no">2</div>
          <div class="step-body">
            <div class="step-title">选择组卷方式</div>
            <div class="step-desc">
              <b>动态组卷</b>：每个考生进入考试时按规则实时抽题，人人题目不同，防作弊效果最好；<br>
              <b>抽题组卷</b>：按章节、题型、难度随机抽取固定题目生成试卷，全卷一致；<br>
              <b>手动组卷</b>：从题库中逐题挑选，适合重点考核指定知识点。
            </div>
          </div>
        </div>
        <div class="guide-step">
          <div class="step-no">3</div>
          <div class="step-body">
            <div class="step-title">选择试卷类型</div>
            <div class="step-desc">
              <b>固定试卷</b>：设置统一的开考时间（开始～结束），考生在时段内进入考试，按结束时间倒计时，交卷后立即查看成绩，适合全院统一时间的正式考核；<br>
              <b>时段试卷</b>：同样设置开始/结束时间，考生在时段内作答，区别是交卷后不立即跳转成绩页，适合分批开考、考试时段结束后再统一查看成绩；<br>
              <b>任务试卷</b>：不设考试时间窗口，也无结束时间倒计时，考生被分配后可随时作答，交卷后立即查看成绩，适合日常学习任务、课后练习。
            </div>
          </div>
        </div>
        <div class="guide-step">
          <div class="step-no">4</div>
          <div class="step-body">
            <div class="step-title">发布考试</div>
            <div class="step-desc">设置试卷名称、考试时间（开始/结束）、考试时长、考生范围（部门/人员）、防作弊切屏次数上限等。发布后考生在「考试大厅」可见。</div>
          </div>
        </div>
        <div class="guide-step">
          <div class="step-no">5</div>
          <div class="step-body">
            <div class="step-title">考生参加考试</div>
            <div class="step-desc">考生在「考试大厅」进入考试，支持暂存；切屏超限时系统自动强制收卷。监考与强制收卷/退回重答请到「考务管理 → 考试管理」操作。</div>
          </div>
        </div>
        <div class="guide-step">
          <div class="step-no">6</div>
          <div class="step-body">
            <div class="step-title">判分与成绩</div>
            <div class="step-desc">交卷后系统自动判分：客观题（单选/多选/判断等）即时出分；主观题由阅卷人评分。成绩可在「考务管理-考试记录」查看并导出，同时计入首页排名统计。</div>
          </div>
        </div>
        <div class="guide-tip">
          <i class="el-icon-info"></i> 建议：考核重要考试优先使用「动态组卷」，日常练习使用「抽题组卷」。
        </div>
      </div>
      <span slot="footer" class="dialog-footer">
        <el-button type="primary" @click="guideVisible = false">我知道了</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import { listPaper, getPaper, delPaper, createPaper, updatePaper, editPaper, auditPaper, exportPapers,exportMonitor,copyPaper } from "@/api/paper/paper";
import { listQuestion, getQuestion } from "@/api/paper/question";
import {  deptTreeSelect } from "@/api/system/user";
import {  allocatedUserList } from "@/api/system/role";
import { listDept } from "@/api/system/dept";
import { safeHtml } from "@/utils/safeHtml";
import Treeselect from "@riophae/vue-treeselect";
import QuestionInfo from "../question/questionInfo";
import "@riophae/vue-treeselect/dist/vue-treeselect.css";

export default {
  name: "Paper",
  components: { Treeselect,QuestionInfo },
  dicts: ['question_type','paper_status','paper_type','question_level','paper_compose','paper_audit','grade_status'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 组卷说明弹窗
      guideVisible: false,
      // 列表刷新标记（保存组卷后返回列表时按时间戳触发刷新）
      uniqueId: "",
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 试题数
      totalQuestion: 0,
      //用户数
      totalUser: 0,
      // 考试试卷表格数据
      paperList: [],
      groups: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      openQuestion: false,
      openUser: false,
      // 部门树选项
      deptOptions: [],      
      // 试题表格数据
      questionList: [],
      // 用户表格数据
      userList: [],
      //当前组index
      groupIndex: 0,
      exportDialogVisible: false,
      exportResult: '',
      timerId: null,
      // 试卷审核弹窗
      auditOpen: false,
      auditForm: {
        id: null,
        paperName: "",
        auditStatus: "1",
        auditRemark: ""
      },
      auditRules: {
        auditStatus: [
          { required: true, message: "请选择审核结果", trigger: "change" }
        ],
        auditRemark: [
          { validator: (rule, value, callback) => {
              if (this.auditForm.auditStatus == '2' && !value) {
                callback(new Error("驳回时必须填写审核意见"));
              } else {
                callback();
              }
            }, trigger: "blur" }
        ]
      },
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        deptId: null,
        depts: null,
        paperName: null,
        beginTime: null,
        endTime: null,
        duration: 60,
        paperScore: null,
        status: null,
        paperType: null,
        composeType: null,
        grades: null,
        auditStatus: null,
      },
      // 查询参数
      queryQuestionParams: {
        pageNum: 1,
        pageSize: 10,
        deptId: null,
        versionNo: null,
        questionType: null,
        repoId: null,
        sectionId: null,
        level: null,
      },
      // 查询参数
      queryUserParams: {
        pageNum: 1,
        pageSize: 10,
        deptId: null,
        roleId: null,
      },
      // 表单参数
      form: {},
      questionForm: {},
      // 表单校验
      rules: {
        paperName: [
          { required: true, message: "试卷名称不能为空", trigger: "blur" }
        ],
        paperType: [
          { required: true, message: "试卷类型不能为空", trigger: "blur" }
        ],
        duration: [
          { required: true, message: "考试时长不能为空", trigger: "blur" }
        ],
      }
    };
  },
  created() {
    this.uniqueId = this.$route.query.t;
    this.getList();
  },
  activated() {
    const time = this.$route.query.t;
    if (time != null && time != this.uniqueId) {
      this.uniqueId = time;
      this.getList();
    }
  },
  beforeDestroy() {
    this.stopExportTimer()
  },
  methods: {
    /** 前往前台考试大厅（考生端） */
    goFrontHall() {
      this.$router.push('/portal/list')
    },
    /** 查询考试试卷列表 */
    getList() {
      this.loading = true;
      listPaper(this.queryParams).then(response => {
        this.paperList = response.rows;
        this.total = response.total;
        this.loading = false;
      });
    },
    getQuestionList() {
      this.loading = true;
      listQuestion(this.queryQuestionParams).then(response => {
        this.questionList = response.rows;
        this.totalQuestion = response.total;
        this.loading = false;
        this.$nextTick(()=>{
          this.questionList.forEach(row=>{
            this.form.groups.forEach(group=>{
              group.questions.forEach(question=>{
                if(question.id==row.id){
                  this.$refs.questionTable.toggleRowSelection(row,true);
                }
              })
            })
          });
        });      
      });
    },
    getUserList() {
      this.loading = true;
      this.queryUserParams.roleId = 2;
      allocatedUserList(this.queryUserParams).then(response => {
        this.userList = response.rows;
        this.totalUser = response.total;
        this.loading = false;
        this.$nextTick(()=>{multiple
          this.userList.forEach(row=>{
            this.form.gradeUsers.forEach(grade=>{
              if(grade.userId==row.userId){
                this.$refs.userTable.toggleRowSelection(row,true);
              }
          })
          });
        });      
      });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        id: null,
        deptId: null,
        depts: null,
        deptList: [],
        groups: [{ groupName:"2",questions: []}],
        gradeUsers: [],
        paperName: null,
        beginTime: null,
        endTime: null,
        duration: 60,
        paperScore: null,
        status: null,
        paperType: null,
        composeType: null,
        grades: null,
        delFlag: null,
        createBy: null,
        createTime: null,
        updateBy: null,
        updateTime: null
      };
      this.resetForm("form");
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    handleQuestionQuery() {
      this.queryQuestionParams.pageNum = 1;
      this.getQuestionList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    /** 重置按钮操作 */
    resetQuestionQuery() {
      this.resetForm("queryQuestionForm");
      this.handleQuestionQuery();
    },
    /** 搜索按钮操作 */
    handleUserQuery() {
      this.queryUserParams.pageNum = 1;
      this.getUserList();
    },
    /** 重置按钮操作 */
    resetUserQuery() {
      this.resetForm("queryUserForm");
      this.handleUserQuery();
    },    
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.id)
      this.single = selection.length!==1
      this.multiple = !selection.length
    },
    // 多选框选中数据
    handleSelectionQuestionChange(selection,row) {
      let selected = selection.length && selection.indexOf(row) !== -1;
      this.paperEditQuestion(row,selected);
    },
    // 多选框选中数据
    handleSelectioUserChange(selection,row) {
      let selected = selection.length && selection.indexOf(row) !== -1;
      let users=this.form.gradeUsers;
      if(selected){
        users.push({userId:row.userId,userName:row.userName,nickName:row.nickName});
      }else{
        users.forEach((user,index)=>{
          if(row.userId==user.userId){
            users.splice(index,1);
          }
      });
      }
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "创建试卷";
      listDept().then(response => {
        this.deptOptions = this.handleTree(response.data, "deptId");
      });
    },
    /** 新增按钮操作 */
    handleAddPaper(composeType) {
      this.$router.push("/paper/add/" + composeType);
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      // this.reset();
      const id = row.id || this.ids
      listDept().then(response => {
        this.deptOptions = this.handleTree(response.data, "deptId");
      });
      getPaper(id).then(response => {
        this.form = response.data;
        if(this.form.depts){
          this.form.deptList=[];
          this.form.depts.split(",").forEach(dept=>{this.form.deptList.push(parseInt(dept))});
        }
        if(!this.form.groups){
          this.form.groups=[{ groupName:'2'}];
        }
        if(!this.form.grades){
          this.form.gradeUsers = [];
        }
        this.open = true;
        this.title = "编辑试卷";
      });     
    },
    // 修改考试状态
    changeStatus(row,status){
      if(status == '1' && row.auditStatus != '1'){
        this.$modal.msgError("试卷未通过审题审核，不能发布");
        return;
      }
      const id = row.id || this.ids
      editPaper({id:id,status:status}).then(response => {
        this.getList();
      });
    },
    // 打开试卷审核弹窗
    handleAudit(row) {
      this.auditForm = {
        id: row.id,
        paperName: row.paperName,
        auditStatus: "1",
        auditRemark: ""
      };
      this.auditOpen = true;
      this.$nextTick(() => {
        this.$refs.auditForm && this.$refs.auditForm.clearValidate();
      });
    },
    // 切换审核结果时重新校验意见必填
    handleAuditTypeChange() {
      this.$nextTick(() => {
        this.$refs.auditForm && this.$refs.auditForm.validateField("auditRemark");
      });
    },
    // 提交试卷审核
    submitAudit() {
      this.$refs["auditForm"].validate(valid => {
        if (!valid) {
          return;
        }
        auditPaper({
          id: this.auditForm.id,
          auditStatus: this.auditForm.auditStatus,
          auditRemark: this.auditForm.auditStatus == '2' ? this.auditForm.auditRemark : ""
        }).then(response => {
          this.$modal.msgSuccess("审核完成");
          this.auditOpen = false;
          this.getList();
        });
      });
    },
    // 复制试卷
    copyPaper(row){
      const id = row.id
      const that = this;
      this.$modal.confirm('是否复制试卷编号为"' + id + '"的试卷？').then(function() {
        copyPaper(id).then(response => {
          that.getList();
          that.$modal.msgSuccess("拷贝成功");
         });
      }).then(() => {
      }).catch(() => {});
    },
    changeDefaultScore(index){
      let score=0;
      this.form.groups.forEach((group,groupIndex)=>{    
         group.questions.forEach(question=>{
          if(index==groupIndex){
            question.score = group.defaultScore;
          }
          score=score+question.score;
         })
      })
      this.form.paperScore = score;
    },
    changeQuestionScore(){
      this.changeDefaultScore(-1);
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          let depts = ""
          this.form.deptList.forEach(dept=>{
            depts += dept+","
          })   
          if(depts.length>0){
            depts=depts.substring(0,depts.length-1)
          }
          this.form.depts = depts

          let grades = ""
          this.form.gradeUsers.forEach(grade=>{
            grades += grade.userId+","
          })   
          if(grades.length>0){
            grades=grades.substring(0,grades.length-1)
          }
          this.form.grades = grades

          if (this.form.id != null) {
            updatePaper(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            createPaper(this.form).then(response => {
              this.$modal.msgSuccess("新增成功");
              this.open = false;
              this.getList();
            });
          }
        }
      });
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const ids = row.id || this.ids;
      this.$modal.confirm('是否确认删除考试试卷编号为"' + ids + '"的数据项？').then(function() {
        return delPaper(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      if (this.multiple) {
        this.$modal.msgError('请勾选需要导出的考试！')
        return
      }
      if (this.ids.length !== 1) {
        this.$modal.msgError('导出仅支持单个考试，请只勾选一份试卷')
        return
      }
      const that = this
      this.stopExportTimer()
      this.exportResult = '<div style="padding:10px 20px 0;">正在创建导出任务...</div>'
      this.exportDialogVisible = true
      exportPapers(this.ids[0]).then(response => {
        const uuid = response.msg
        if (!uuid) {
          that.exportResult = '<div style="padding:10px 20px 0;color:#f56c6c;">导出任务创建失败，请重试</div>'
          return
        }
        that.exportMonitorResult(uuid)
        that.timerId = setInterval(function () {
          that.exportMonitorResult(uuid)
        }, 1500)
      })
    },
    stopExportTimer() {
      if (this.timerId) {
        clearInterval(this.timerId)
        this.timerId = null
      }
    },
    exportMonitorResult(uuid){
      exportMonitor(uuid).then(response => {
        const data = response.data || {}
        this.exportResult = "<div style='overflow: auto;overflow-x: hidden;max-height: 70vh;padding: 10px 20px 0;'>" + safeHtml(data.result) + "</div>";
        // status: 0处理中 1完成 2失败
        if (data.status === '1') {
          this.stopExportTimer()
          this.download('/paper/paper/downLoadExport/' + uuid, {}, `exam_${new Date().getTime()}.zip`)
        } else if (data.status === '2') {
          this.stopExportTimer()
        }
      }).catch(() => {
        this.stopExportTimer()
      });
    },
    /** 查询部门下拉树结构 */
    getDeptTree() {
      deptTreeSelect().then(response => {
        this.deptOptions = response.data;
      });
    },
    /** 转换部门数据结构 */
    normalizer(node) {
      if (node.children && !node.children.length) {
        delete node.children;
      }
      return {
        id: node.deptId,
        label: node.deptName,
        children: node.children
      };
    },
    treeSelectDeselect(raw) {
      console.log(raw, 'deselect-->>'+raw.deptId);
      let deptList=this.form.deptList;
      deptList.forEach((dept,index)=>{
        if(dept==raw.deptId){
          deptList.splice(index,1);
        }
      })  
    },
    // 添加标题
    groupAdd() {
      let groups = this.form.groups;
      console.log(groups)
      if(groups!=undefined){
        groups.push({ groupName:'1',questions: []});
      }else{
        this.form.groups=[{ groupName:'2',questions: []}];
      }
    },
    groupRemove(index){
      this.form.groups.splice(index,1)
    },
    questionAdd(index){
      this.openQuestion = true;
      this.getQuestionList();
      this.groupIndex = index;
    },
    questionGradeUsers(){
      this.openUser = true;
      this.getUserList();
    },
    questionRemove(questions,index){
      questions.splice(index,1)
      this.changeQuestionScore();
    },
    /** 添加或删除试题 */
    paperEditQuestion(row,selected) {
      const id = row.id || this.ids
      let groups=this.form.groups;
      if(selected){
        getQuestion(id).then(response => {
          let quesion = response.data;
          if(quesion.questionType=="0"||quesion.questionType=="1"){
            quesion.options.forEach(item=>{
                  //item.checked=item.answerFlag=="1"
                })
          }
          if(quesion.questionType=="8"||quesion.questionType=="9"){
            quesion.questions.forEach(qustion=>{
                qustion.options.forEach(option=>{
                 // option.checked=option.answerFlag=="1"
                })
            })
          }
          if(quesion.questionType=="10"){
            quesion.answerFlag=quesion.answerFlag+""
          }
          groups.forEach((group,index)=>{
            if(index==this.groupIndex){
              quesion.score = group.defaultScore || 0;
              group.questions.push(quesion)
            }
          })
          this.changeQuestionScore();
        });
      }else{
        groups.forEach(group=>{
          group.questions.forEach((question,index)=>{
            if(question.id==id){
              group.questions.splice(index,1);
            }
          });
        });
        this.changeQuestionScore();  
      }
    },     
  }
};
</script>

<style lang="scss" scoped>
/* 组卷说明按钮：高亮呼吸动效 */
.guide-btn {
  animation: guide-glow 2s ease-in-out infinite;
}
@keyframes guide-glow {
  0%, 100% { box-shadow: 0 0 0 0 rgba(230, 162, 60, .55); }
  50% { box-shadow: 0 0 10px 3px rgba(230, 162, 60, .55); }
}

.guide-content {
  .guide-step {
    display: flex;
    margin-bottom: 16px;

    .step-no {
      flex-shrink: 0;
      width: 28px;
      height: 28px;
      line-height: 28px;
      text-align: center;
      border-radius: 50%;
      background: #1a7f64;
      color: #fff;
      font-weight: bold;
      margin-right: 12px;
      margin-top: 2px;
    }
    .step-body {
      flex: 1;
      .step-title {
        font-weight: bold;
        color: #303133;
        margin-bottom: 4px;
      }
      .step-desc {
        font-size: 13px;
        color: #606266;
        line-height: 1.8;
      }
    }
  }
  .guide-tip {
    background: #fdf6ec;
    border: 1px solid #faecd8;
    border-radius: 6px;
    color: #b88230;
    font-size: 13px;
    padding: 10px 12px;
    i { margin-right: 4px; }
  }
}
</style>
