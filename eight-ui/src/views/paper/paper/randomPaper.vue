<template>
  <div class="app-container">
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-row>
            <el-col :span="6">
              <el-card class="box-card">
                <div slot="header" class="clearfix">
                  <span>抽提组卷</span>
                </div>
                <div>
                  <el-row>
                    <el-form-item label="组卷策略：" label-width="120px"  prop="composeStrategy">
                      <el-checkbox-group v-model="form.composeStrategy" size="small" @change="changeComposeStrategy">
                        <el-checkbox-button v-for="dict in dict.type.compose_strategy" :label="dict.value" :key="dict.value">{{dict.label}}</el-checkbox-button>
                      </el-checkbox-group>
                    </el-form-item>
                  </el-row>
                  <el-row v-show="!showRepo">
                      <el-form-item label="选择题库：" label-width="120px"  prop="sectionList">
                        <treeselect v-model="form.sectionList" size="small" prop="deptList"  :options="repoOptionsSelect"  :multiple="true" :normalizer="normalizerRepo"  placeholder="请选择题库" />
                      </el-form-item>
                  </el-row>
                  <el-row  v-show="!showLevel">
                    <el-form-item label="选择难度：" label-width="120px"  prop="levelList">
                      <el-select v-model="form.levelList" size="small" multiple clearable placeholder="难度" style="width:100%">
                          <el-option 
                            v-for="level in questionLevel"
                            :key="level.dictValue"
                            :label="level.dictLabel"
                            :value="level.dictValue"
                          ></el-option>
                        </el-select>
                    </el-form-item>
                  </el-row>
                  <el-row>
                    <el-form-item label-width="120px" :key="config.questionType" :label="config.label+'：'"  v-for="config in paperConfigs">
                      <el-input-number v-model="config.questionAmount"  size="mini" :min="0.0"  placeholder="题数" style="width:100px"/>
                      <el-input-number v-model="config.defaultScore" size="mini" :min="0" :precision="1" :step="0.5" placeholder="分值" style="width:90px;margin-left:8px"/>
                      <span v-if="countMap[config.questionType]!=null" :style="{marginLeft:'8px',fontSize:'12px',color: countMap[config.questionType] < (config.questionAmount||0) ? '#F56C6C' : '#67C23A'}">可用{{countMap[config.questionType]}}题</span>
                      <el-select v-show="showLevel" v-model="config.levelList" size="mini" multiple clearable placeholder="难度" style="width:40%">
                        <el-option
                          v-for="level in questionLevel"
                          :key="level.dictValue"
                          :label="level.dictLabel"
                          :value="level.dictValue"
                        ></el-option>
                      </el-select>
                      <treeselect v-show="showRepo" size="small" v-model="config.sectionList" prop="sectionList"  :options="repoOptionsSelect"  :multiple="true" :normalizer="normalizerRepo"  placeholder="请选择题库" />
                    </el-form-item>
                  </el-row>
                  <el-row style="margin-bottom:10px;font-size:13px">
                    预计总分：<b style="color:#409EFF">{{previewTotalScore}}</b>分　总题数：{{previewTotalCount}}
                  </el-row>
                  <el-row>
                    <el-button type="warning" plain size="mini" @click="previewCount">查询题量</el-button>
                    <el-button type="success" size="mini" @click="getQuestions">开始组卷</el-button>
                  </el-row>
                </div>
              </el-card>
            </el-col>
            <el-col :span="18">      
              <el-card class="box-card">
                <div slot="header" class="clearfix">
                  <span>编辑试卷</span>
                </div>
                <div>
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
                    <el-col :span="6">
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
                    <el-col :span="10" v-if="form.paperType==0||form.paperType==1">
                      <el-form-item label="考试时间">
                      <el-date-picker
                          v-model="paperTime"
                          type="datetimerange"
                          start-placeholder="开始日期"
                          end-placeholder="结束日期">
                        </el-date-picker>
                      </el-form-item>
                    </el-col>
                    <el-col :span="4" v-if="form.paperType==1">
                      <!-- <el-form-item label="总分" prop="paperScore">
                        {{form.paperScore}}
                      </el-form-item> -->
                      <el-form-item label="时长(分)" prop="duration">
                        <el-input-number v-model="form.duration" :min="1"  placeholder="请输入时长"  required/>
                      </el-form-item>
                    </el-col>
                  </el-row>
                  <el-row>
                    <el-col :span="24">
                      <el-form-item label="考试模式" prop="patternList">
                        <el-checkbox-group v-model="form.patternList" size="small" >
                          <el-checkbox-button v-for="dict in dict.type.paper_pattern" :label="dict.value" :key="dict.value">{{dict.label}}</el-checkbox-button>
                        </el-checkbox-group>
                        <el-input-number v-if="form.patternList && form.patternList.indexOf('3') !== -1" v-model="form.switchLimit" :min="0" :max="99" size="mini" style="margin-left:12px" controls-position="right" />
                        <span v-if="form.patternList && form.patternList.indexOf('3') !== -1" style="margin-left:6px;font-size:12px;color:#909399">切屏次数上限(0不限)</span>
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
                          <el-input-number v-model="group.defaultScore" :min="0.0" size="mini" placeholder="默认分值" @change="changeDefaultScore(index)" style="margin-left:20px" required/>
                        </el-form-item>
                      </el-col>
                    </el-row>
                    <el-row >
                      <el-form-item :label="'题目'+(questonIndex+1)+'：'" :key="questonIndex" v-for="(question,questonIndex) in group.questions" >
                        <el-col :span="20">
                          <el-card> 
                            <QuestionInfo :questionType="question.questionType" :question="question"/>
                          </el-card>
                        </el-col>
                        <el-col :span="4">
                          <el-input-number v-model="question.score" size="mini" @change="changeQuestionScore()" :min="0.0" required/>
                          <el-button type="danger" plain size="mini" @click="questionRemove(group.questions,questonIndex)">删除</el-button>
                        </el-col>
                      </el-form-item>
                    </el-row>
                  </el-row>
                  <el-row >
                      <el-button type="primary" @click="submitForm">确 定</el-button>
                      <el-button @click="cancel">取 消</el-button>
                      <el-button type="success" @click="groupAdd">添加大题</el-button>
                  </el-row>
                </div>
            </el-card>    
            </el-col>
        </el-row>
      </el-form>


    <el-dialog title="选择试题" :visible.sync="openQuestion" width="80%" append-to-body>
      <el-col :span="20" :xs="24">
        <el-form :model="queryQuestionParams" ref="queryQuestionForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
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
          <el-form-item label="章节" prop="sectionId">
            <treeselect
              v-model="queryQuestionParams.sectionId"
              :options="repoOptionsSelect"
              :normalizer="normalizerRepo"
              :show-count="true"
              placeholder="请选择题库章节"
              style="width: 240px"
            />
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
  </div>
</template>

<script>
import { getPaper, createPaper, updatePaper, getQuestions, countQuestions } from "@/api/paper/paper";
import { listQuestion, getQuestion } from "@/api/paper/question";
import { listRepo } from "@/api/paper/repo";
import {  allocatedUserList } from "@/api/system/role";
import { listDept } from "@/api/system/dept";
import { getDicts } from "@/api/system/dict/data";
import QuestionInfo from "../question/questionInfo";
import Treeselect from "@riophae/vue-treeselect";
import "@riophae/vue-treeselect/dist/vue-treeselect.css";


export default {
  name: "Paper",
  components: { Treeselect,QuestionInfo },
  dicts: ['question_type','paper_status','paper_type','question_level','compose_strategy','paper_pattern'],
  data() {
    return {
      // 遮罩层
      loading: true,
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
      questionLevel: [],
      // 弹出层标题
      title: "1",
      // 是否显示弹出层
      open: false,
      // 是否显示试题
      openQuestion: false,
      openUser: false,
      // 是否显示难度设置
      showLevel: false,
      // 是否显示题库设置
      showRepo: false,
      // 是否显示分数设置
      showScore: false,
      // 部门树选项
      deptOptions: [],
      // 题库章节 
      repoOptionsSelect: [],     
      // 试题表格数据
      questionList: [],
      // 用户表格数据
      userList: [],
      // 考试起止时间
      paperTime: [],
      //当前组index
      groupIndex: 0,
      paperConfigs: [],
      // 题量预览：questionType -> 可用题量
      countMap: {},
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
    this.handleAdd();
    //this.handleUpdate(7);
    this.getTreeselect();
    getDicts("question_level").then(response=>{
      this.questionLevel = response.data;
    })
    getDicts("question_type").then(response=>{
      let dicts = response.data;
      dicts.forEach(dict=>{
        let paperConfig = {};
        paperConfig.questionType = dict.dictValue;
        paperConfig.label = dict.dictLabel;
        paperConfig.levels = "";
        paperConfig.questionAmount = 0;
        paperConfig.defaultScore = 0;
        this.paperConfigs.push(paperConfig);
      });
    })
  },
  computed: {
    // 预计总分 = Σ(各题型数量 × 小题分值)
    previewTotalScore() {
      let total = 0;
      this.paperConfigs.forEach(c => {
        total += (c.questionAmount || 0) * (c.defaultScore || 0);
      });
      return total;
    },
    // 总题数
    previewTotalCount() {
      let total = 0;
      this.paperConfigs.forEach(c => {
        total += (c.questionAmount || 0);
      });
      return total;
    }
  },
  methods: {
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
        this.$nextTick(()=>{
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
        composeStrategy: [],
        sections: null,
        sectionList: [],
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
        updateTime: null,
        patternList: [],
        switchLimit: 0,
      };
      this.resetForm("form");
    },
    handleQuestionQuery() {
      this.queryQuestionParams.pageNum = 1;
      this.getQuestionList();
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
      listDept().then(response => {
        this.deptOptions = this.handleTree(response.data, "deptId");
      });
    },
    /** 查询题库下拉树结构 */
    getTreeselect() {
      this.title = ["1"];
      listRepo().then(response => {
        this.repoOptionsSelect = this.handleTree(response.data, "repoId");
      });
    },
    /** 修改按钮操作 */
    handleUpdate(id) {
      // this.reset();
      this.getTreeselect();
      listDept().then(response => {
        this.deptOptions = this.handleTree(response.data, "deptId");
      });
      this.form.composeStrategy = [];
      getPaper(id).then(response => {
        this.form = response.data;
        this.form.patternList = [];
        if(this.form.depts){
          this.form.deptList=[];
          this.form.depts.split(",").forEach(dept=>{this.form.deptList.push(dept)});
        }
        if(!this.form.groups){
          this.form.groups=[{ groupName:'2', questions:[] }];
        }
        // 阅卷人列表兜底初始化，提交时按此字段拼接，缺失会抛空指针
        if(!this.form.gradeUsers){
          this.form.gradeUsers = [];
        }
        if(this.form.beginTime){
          this.paperTime[0] = this.parseTime(this.form.beginTime);
        }
        if(this.form.endTime){
          this.paperTime[1] = this.parseTime(this.form.endTime);
        }
        this.form.composeStrategy = [];
        this.form.composeStrategy.push("3");
        this.changeComposeStrategy();
        if(this.form.patterns){
          this.form.patterns.split(",").forEach(pattern=>{
            this.form.patternList.push(pattern)});
        }
      });     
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
    changePaperScore(){
      this.changeDefaultScore(-1);
    },
    changeComposeStrategy(){
      let showRepoFlag = false;
      let showScoreFlag = false;
      let showLevelFlag = false;
      this.form.composeStrategy.forEach(strategy=>{
        if(strategy == '1'){
          showRepoFlag = true;
          this.form.sectionList = [];
        }
        if(strategy == '2'){
          showScoreFlag = true;
        }
        if(strategy == '3'){
          showLevelFlag = true;
          this.form.levelList = [];
        }
      });
      this.showRepo = showRepoFlag;
      this.showScore = showScoreFlag;
      this.showLevel = showLevelFlag;
      this.$forceUpdate();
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
          this.form.beginTime = this.parseTime(this.paperTime[0]);
          this.form.endTime = this.parseTime(this.paperTime[1]);
          this.initPattern();
          // 抽题组卷类型码为 1（ComposeTypeEnum.Random），不传会落库成默认值 0（动态组卷）
          this.form.composeType = '1';
          if (this.form.id != null) {
            updatePaper(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              // 关闭当前组卷页签并回到试卷列表并刷新
              this.$tab.closeOpenPage({ path: '/paper/paper', query: { t: Date.now() } });
            });
          } else {
            createPaper(this.form).then(response => {
              this.$modal.msgSuccess("新增成功");
              // 关闭当前组卷页签并回到试卷列表并刷新
              this.$tab.closeOpenPage({ path: '/paper/paper', query: { t: Date.now() } });
            });
          }
        }
      });
    },
    /**处理考试模式 */
    initPattern(){
      let patterns = ""
      this.form.patternList.forEach(pattern=>{
        patterns += pattern+",";
      })   
      if(patterns.length>0){
        patterns=patterns.substring(0,patterns.length-1);
      }
      this.form.patterns = patterns;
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
     /** 转换试题题库章节数据结构 */
    normalizerRepo(node) {
      if (node.children && !node.children.length) {
        delete node.children;
      }
      return {
        id: node.repoId,
        label: node.repoName,
        children: node.children
      };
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
    getQuestions() {
      this.form.configs = this.paperConfigs;
      //console.log(JSON.stringify(this.form));
      getQuestions(this.form).then(response=>{
        this.form.groups = response.data.groups;
      });
    },
    /** 预览各题型可用题量 */
    previewCount() {
      this.form.configs = this.paperConfigs;
      let hasInput = this.paperConfigs.some(c => c.questionAmount > 0);
      if (!hasInput) {
        this.$modal.msgWarning("请先填写各题型题数");
        return;
      }
      countQuestions(this.form).then(response => {
        let map = {};
        (response.data || []).forEach(item => {
          map[item.questionType] = item.available;
        });
        this.countMap = map;
      });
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
      this.changePaperScore();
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
          this.changePaperScore();
        });
      }else{
        groups.forEach(group=>{
          group.questions.forEach((question,index)=>{
            if(question.id==id){
              group.questions.splice(index,1);
            }
          });
        });
        this.changePaperScore();  
      }
    },     
  }
};
</script>
