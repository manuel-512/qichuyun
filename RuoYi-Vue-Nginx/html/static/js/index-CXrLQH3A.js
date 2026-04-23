import{f as dt,i as pt,A as ut,ab as $t,a3 as mt}from"./vendor-element-plus-BoasXrR-.js";import{A as ft,c as vt,D as ht}from"./index-ynJvg_d0.js";import{r as w,g as gt,l as G,h as bt,V as yt,y as O,B as E,D as h,u as p,O as x,Q as m,I as y,aR as D,P as J,z as wt,J as xt,R as _t,j as Mt,n as L}from"./vendor-vue-BxCV1f6S.js";import{cD as Ct,cE as kt}from"./vendor-YBXVZYA-.js";import{t as N,i as St,s as zt,l as It,R as Ot,f as Et}from"./RightPanel-BSyiN2u1.js";import{t as Dt,b as Nt}from"./index-CrGCOQSv.js";import Rt from"./DraggableItem-b-v5z4N6.js";import At from"./CodeTypeDialog-D-pjE0po.js";import"./IconsDialog-k2ZbWb1p.js";import"./TreeNodeDialog-DJ89seBL.js";const S=[];function Ft(){S.length===0&&S.push({layout:"colFormItem",tagIcon:"input",label:"手机号",vModel:"mobile",formId:6,tag:"el-input",placeholder:"请输入手机号",defaultValue:"",span:24,style:{width:"100%"},clearable:!0,prepend:"",append:"","prefix-icon":"Cellphone","suffix-icon":"",maxlength:11,"show-word-limit":!0,readonly:!1,disabled:!1,required:!0,changeTag:!0,regList:[{pattern:"/^1(3|4|5|7|8|9)\\d{9}$/",message:"手机号格式错误"}]})}function Vt(){S.splice(0,S.length)}let R,A;function jt(t){return`<el-dialog v-model="dialogVisible"  @open="onOpen" @close="onClose" title="Dialog Titile">
    ${t}
    <template #footer>
      <el-button @click="close">取消</el-button>
	  <el-button type="primary" @click="handelConfirm">确定</el-button>
    </template>
  </el-dialog>`}function Bt(t){return`<template>
    <div class="app-container">
      ${t}
    </div>
  </template>`}function Jt(t){return`<script setup>
    ${t}
  <\/script>`}function Ut(t){return`<style>
    ${t}
  </style>`}function Pt(t,e,o){let i="";t.labelPosition!=="right"&&(i=`label-position="${t.labelPosition}"`);const a=t.disabled?`:disabled="${t.disabled}"`:"";let l=`<el-form ref="${t.formRef}" :model="${t.formModel}" :rules="${t.formRules}" size="${t.size}" ${a} label-width="${t.labelWidth}px" ${i}>
      ${e}
      ${Tt(t,o)}
    </el-form>`;return A&&(l=`<el-row :gutter="${t.gutter}">
        ${l}
      </el-row>`),l}function Tt(t,e){let o="";return t.formBtns&&e==="file"&&(o=`<el-form-item>
          <el-button type="primary" @click="submitForm">提交</el-button>
          <el-button @click="resetForm">重置</el-button>
        </el-form-item>`,A&&(o=`<el-col :span="24">
          ${o}
        </el-col>`)),o}function W(t,e){return A||t.span!==24?`<el-col :span="${t.span}">
      ${e}
    </el-col>`:e}const H={colFormItem(t){let e="";t.labelWidth&&t.labelWidth!==R.labelWidth&&(e=`label-width="${t.labelWidth}px"`);const o=!N[t.tag]&&t.required?"required":"",i=q[t.tag]?q[t.tag](t):null;let a=`<el-form-item ${e} label="${t.label}" prop="${t.vModel}" ${o}>
        ${i}
      </el-form-item>`;return a=W(t,a),a},rowFormItem(t){const e=t.type==="default"?"":`type="${t.type}"`,o=t.type==="default"?"":`justify="${t.justify}"`,i=t.type==="default"?"":`align="${t.align}"`,a=t.gutter?`gutter="${t.gutter}"`:"",l=t.children.map(r=>H[r.layout](r));let c=`<el-row ${e} ${o} ${i} ${a}>
      ${l.join(`
`)}
    </el-row>`;return c=W(t,c),c}},q={"el-button":t=>{const{disabled:e}=b(t),o=t.type?`type="${t.type}"`:"",i=t.icon?`icon="${t.icon}"`:"",a=t.size?`size="${t.size}"`:"";let l=Kt(t);return l&&(l=`
${l}
`),`<${t.tag} ${o} ${i} ${a} ${e}>${l}</${t.tag}>`},"el-input":t=>{const{disabled:e,vModel:o,clearable:i,placeholder:a,width:l}=b(t),c=t.maxlength?`:maxlength="${t.maxlength}"`:"",r=t["show-word-limit"]?"show-word-limit":"",d=t.readonly?"readonly":"",f=t["prefix-icon"]?`prefix-icon='${t["prefix-icon"]}'`:"",g=t["suffix-icon"]?`suffix-icon='${t["suffix-icon"]}'`:"",u=t["show-password"]?"show-password":"",C=t.type?`type="${t.type}"`:"",z=t.autosize&&t.autosize.minRows?`:autosize="{minRows: ${t.autosize.minRows}, maxRows: ${t.autosize.maxRows}}"`:"";let _=Gt(t);return _&&(_=`
${_}
`),`<${t.tag} ${o} ${C} ${a} ${c} ${r} ${d} ${e} ${i} ${f} ${g} ${u} ${z} ${l}>${_}</${t.tag}>`},"el-input-number":t=>{const{disabled:e,vModel:o,placeholder:i}=b(t),a=t["controls-position"]?`controls-position=${t["controls-position"]}`:"",l=t.min?`:min='${t.min}'`:"",c=t.max?`:max='${t.max}'`:"",r=t.step?`:step='${t.step}'`:"",d=t["step-strictly"]?"step-strictly":"",f=t.precision?`:precision='${t.precision}'`:"";return`<${t.tag} ${o} ${i} ${r} ${d} ${f} ${a} ${l} ${c} ${e}></${t.tag}>`},"el-select":t=>{const{disabled:e,vModel:o,clearable:i,placeholder:a,width:l}=b(t),c=t.filterable?"filterable":"",r=t.multiple?"multiple":"";let d=Lt(t);return d&&(d=`
${d}
`),`<${t.tag} ${o} ${a} ${e} ${r} ${c} ${i} ${l}>${d}</${t.tag}>`},"el-radio-group":t=>{const{disabled:e,vModel:o}=b(t),i=`size="${t.size}"`;let a=Wt(t);return a&&(a=`
${a}
`),`<${t.tag} ${o} ${i} ${e}>${a}</${t.tag}>`},"el-checkbox-group":t=>{const{disabled:e,vModel:o}=b(t),i=`size="${t.size}"`,a=t.min?`:min="${t.min}"`:"",l=t.max?`:max="${t.max}"`:"";let c=qt(t);return c&&(c=`
${c}
`),`<${t.tag} ${o} ${a} ${l} ${i} ${e}>${c}</${t.tag}>`},"el-switch":t=>{const{disabled:e,vModel:o}=b(t),i=t["active-text"]?`active-text="${t["active-text"]}"`:"",a=t["inactive-text"]?`inactive-text="${t["inactive-text"]}"`:"",l=t["active-color"]?`active-color="${t["active-color"]}"`:"",c=t["inactive-color"]?`inactive-color="${t["inactive-color"]}"`:"",r=t["active-value"]!==!0?`:active-value='${JSON.stringify(t["active-value"])}'`:"",d=t["inactive-value"]!==!1?`:inactive-value='${JSON.stringify(t["inactive-value"])}'`:"";return`<${t.tag} ${o} ${i} ${a} ${l} ${c} ${r} ${d} ${e}></${t.tag}>`},"el-cascader":t=>{const{disabled:e,vModel:o,clearable:i,placeholder:a,width:l}=b(t),c=t.options?`:options="${t.vModel}Options"`:"",r=t.props?`:props="${t.vModel}Props"`:"",d=t["show-all-levels"]?"":':show-all-levels="false"',f=t.filterable?"filterable":"",g=t.separator==="/"?"":`separator="${t.separator}"`;return`<${t.tag} ${o} ${c} ${r} ${l} ${d} ${a} ${g} ${f} ${i} ${e}></${t.tag}>`},"el-slider":t=>{const{disabled:e,vModel:o}=b(t),i=t.min?`:min='${t.min}'`:"",a=t.max?`:max='${t.max}'`:"",l=t.step?`:step='${t.step}'`:"",c=t.range?"range":"",r=t["show-stops"]?`:show-stops="${t["show-stops"]}"`:"";return`<${t.tag} ${i} ${a} ${l} ${o} ${c} ${r} ${e}></${t.tag}>`},"el-time-picker":t=>{const{disabled:e,vModel:o,clearable:i,placeholder:a,width:l}=b(t),c=t["start-placeholder"]?`start-placeholder="${t["start-placeholder"]}"`:"",r=t["end-placeholder"]?`end-placeholder="${t["end-placeholder"]}"`:"",d=t["range-separator"]?`range-separator="${t["range-separator"]}"`:"",f=t["is-range"]?"is-range":"",g=t.format?`format="${t.format}"`:"",u=t["value-format"]?`value-format="${t["value-format"]}"`:"",C=t["picker-options"]?`:picker-options='${JSON.stringify(t["picker-options"])}'`:"";return`<${t.tag} ${o} ${f} ${g} ${u} ${C} ${l} ${a} ${c} ${r} ${d} ${i} ${e}></${t.tag}>`},"el-date-picker":t=>{const{disabled:e,vModel:o,clearable:i,placeholder:a,width:l}=b(t),c=t["start-placeholder"]?`start-placeholder="${t["start-placeholder"]}"`:"",r=t["end-placeholder"]?`end-placeholder="${t["end-placeholder"]}"`:"",d=t["range-separator"]?`range-separator="${t["range-separator"]}"`:"",f=t.format?`format="${t.format}"`:"",g=t["value-format"]?`value-format="${t["value-format"]}"`:"",u=t.type==="date"?"":`type="${t.type}"`,C=t.readonly?"readonly":"";return`<${t.tag} ${u} ${o} ${f} ${g} ${l} ${a} ${c} ${r} ${d} ${i} ${C} ${e}></${t.tag}>`},"el-rate":t=>{const{disabled:e,vModel:o}=b(t);t.max&&`${t.max}`;const i=t["allow-half"]?"allow-half":"",a=t["show-text"]?"show-text":"",l=t["show-score"]?"show-score":"";return`<${t.tag} ${o} ${i} ${a} ${l} ${e}></${t.tag}>`},"el-color-picker":t=>{const{disabled:e,vModel:o}=b(t),i=`size="${t.size}"`,a=t["show-alpha"]?"show-alpha":"",l=t["color-format"]?`color-format="${t["color-format"]}"`:"";return`<${t.tag} ${o} ${i} ${a} ${l} ${e}></${t.tag}>`},"el-upload":t=>{const e=t.disabled?":disabled='true'":"",o=t.action?`:action="${t.vModel}Action"`:"",i=t.multiple?"multiple":"",a=t["list-type"]!=="text"?`list-type="${t["list-type"]}"`:"",l=t.accept?`accept="${t.accept}"`:"",c=t.name!=="file"?`name="${t.name}"`:"",r=t["auto-upload"]===!1?':auto-upload="false"':"",d=`:before-upload="${t.vModel}BeforeUpload"`,f=`:file-list="${t.vModel}fileList"`,g=`ref="${t.vModel}"`;let u=Ht(t);return u&&(u=`
${u}
`),`<${t.tag} ${g} ${f} ${o} ${r} ${i} ${d} ${a} ${l} ${c} ${e}>${u}</${t.tag}>`}};function b(t){return{vModel:`v-model="${R.formModel}.${t.vModel}"`,clearable:t.clearable?"clearable":"",placeholder:t.placeholder?`placeholder="${t.placeholder}"`:"",width:t.style&&t.style.width?`:style="{width: '100%'}"`:"",disabled:t.disabled?":disabled='true'":""}}function Kt(t){const e=[];return t.default&&e.push(t.default),e.join(`
`)}function Gt(t){const e=[];return t.prepend&&e.push(`<template slot="prepend">${t.prepend}</template>`),t.append&&e.push(`<template slot="append">${t.append}</template>`),e.join(`
`)}function Lt(t){const e=[];return t.options&&t.options.length&&e.push(`<el-option v-for="(item, index) in ${t.vModel}Options" :key="index" :label="item.label" :value="item.value" :disabled="item.disabled"></el-option>`),e.join(`
`)}function Wt(t){const e=[];if(t.options&&t.options.length){const o=t.optionType==="button"?"el-radio-button":"el-radio",i=t.border?"border":"";e.push(`<${o} v-for="(item, index) in ${t.vModel}Options" :key="index" :value="item.value" :disabled="item.disabled" ${i}>{{item.label}}</${o}>`)}return e.join(`
`)}function qt(t){const e=[];if(t.options&&t.options.length){const o=t.optionType==="button"?"el-checkbox-button":"el-checkbox",i=t.border?"border":"";e.push(`<${o} v-for="(item, index) in ${t.vModel}Options" :key="index" :label="item.value" :value="item.label" :disabled="item.disabled" ${i} />`)}return e.join(`
`)}function Ht(t){const e=[];return t["list-type"]==="picture-card"?e.push('<i class="el-icon-plus"></i>'):e.push(`<el-button size="small" type="primary" icon="el-icon-upload">${t.buttonText}</el-button>`),t.showTip&&e.push(`<div slot="tip" class="el-upload__tip">只能上传不超过 ${t.fileSize}${t.sizeUnit} 的${t.accept}文件</div>`),e.join(`
`)}function Qt(t,e){const o=[];R=t,A=t.fields.some(l=>l.span!==24),t.fields.forEach(l=>{o.push(H[l.layout](l))});const i=o.join(`
`);let a=Pt(t,i,e);return e==="dialog"&&(a=jt(a)),R=null,a}const Xt={KB:"1024",MB:"1024 / 1024",GB:"1024 / 1024 / 1024"};function Yt(t,e){t=JSON.parse(JSON.stringify(t));const o=[],i=[],a=[],l=[],c=[],r=[];return t.fields.forEach(f=>{Q(f,o,i,a,c,l,r)}),se(t,e,o.join(`
`),i.join(`
`),a.join(`
`),r.join(`
`),l.join(`
`),c.join(`
`))}function Q(t,e,o,i,a,l,c){if(Zt(t,e),te(t,o),t.options&&t.options.length&&(ee(t,i),t.dataType==="dynamic")){const r=`${t.vModel}Options`,d=Dt(r);oe(`get${d}`,r,a)}t.props&&t.props.props&&ie(t,l),t.action&&t.tag==="el-upload"&&(c.push(`
      // 上传请求路径
      const ${t.vModel}Action = ref('${t.action}')
      // 上传文件列表
      const ${t.vModel}fileList =  ref([])`),a.push(ae(t)),t["auto-upload"]||a.push(ne(t))),t.children&&t.children.forEach(r=>{Q(r,e,o,i,a,l,c)})}function Zt(t,e){if(t.vModel===void 0)return;let o;typeof t.defaultValue=="string"&&!t.multiple?o=`'${t.defaultValue}'`:o=`${JSON.stringify(t.defaultValue)}`,e.push(`${t.vModel}: ${o},`)}function te(t,e){if(t.vModel===void 0)return;const o=[];if(N[t.tag]){if(t.required){const i=Array.isArray(t.defaultValue)?"type: 'array',":"";let a=Array.isArray(t.defaultValue)?`请至少选择一个${t.vModel}`:t.placeholder;a===void 0&&(a=`${t.label}不能为空`),o.push(`{ required: true, ${i} message: '${a}', trigger: '${N[t.tag]}' }`)}t.regList&&Array.isArray(t.regList)&&t.regList.forEach(i=>{i.pattern&&o.push(`{ pattern: new RegExp(${i.pattern}), message: '${i.message}', trigger: '${N[t.tag]}' }`)}),e.push(`${t.vModel}: [${o.join(",")}],`)}}function ee(t,e){if(t.vModel===void 0)return;t.dataType==="dynamic"&&(t.options=[]);const o=`const ${t.vModel}Options = ref(${JSON.stringify(t.options)})`;e.push(o)}function oe(t,e,o){const i=`function ${t}() {
    // TODO 发起请求获取数据
    ${e}.value
  }`;o.push(i)}function ie(t,e){t.dataType==="dynamic"&&(t.valueKey!=="value"&&(t.props.props.value=t.valueKey),t.labelKey!=="label"&&(t.props.props.label=t.labelKey),t.childrenKey!=="children"&&(t.props.props.children=t.childrenKey));const o=`
  // props设置
  const ${t.vModel}Props = ref(${JSON.stringify(t.props.props)})`;e.push(o)}function ae(t){const e=Xt[t.sizeUnit];let o="",i="";const a=[];t.fileSize&&(o=`let isRightSize = file.size / ${e} < ${t.fileSize}
    if(!isRightSize){
      proxy.$modal.msgError('文件大小超过 ${t.fileSize}${t.sizeUnit}')
    }`,a.push("isRightSize")),t.accept&&(i=`let isAccept = new RegExp('${t.accept}').test(file.type)
    if(!isAccept){
      proxy.$modal.msgError('应该选择${t.accept}类型的文件')
    }`,a.push("isAccept"));const l=`
  /**
   * @name: 上传之前的文件判断
   * @description: 上传之前的文件判断，判断文件大小文件类型等
   * @param {*} file
   * @return {*}
   */  
  function ${t.vModel}BeforeUpload(file) {
    ${o}
    ${i}
    return ${a.join("&&")}
  }`;return a.length?l:""}function ne(t){return`function submitUpload() {
    this.$refs['${t.vModel}'].submit()
  }`}function se(t,e,o,i,a,l,c,r){let d=`
    const { proxy } = getCurrentInstance()
    const ${t.formRef} = ref()
    const data = reactive({
      ${t.formModel}: {
        ${o}
      },
      ${t.formRules}: {
        ${i}
      }
    })

    const {${t.formModel}, ${t.formRules}} = toRefs(data)

    ${a}

    ${l}

    ${c}

    ${r}
  `;return e==="dialog"?d+=`
      // 弹窗设置
      const dialogVisible = defineModel()
      // 弹窗确认回调
      const emit = defineEmits(['confirm'])
      /**
       * @name: 弹窗打开后执行
       * @description: 弹窗打开后执行方法
       * @return {*}
       */
      function onOpen(){

      }
      /**
       * @name: 弹窗关闭时执行
       * @description: 弹窗关闭方法，重置表单
       * @return {*}
       */
      function onClose(){
        ${t.formRef}.value.resetFields()
      }
      /**
       * @name: 弹窗取消
       * @description: 弹窗取消方法
       * @return {*}
       */
      function close(){
        dialogVisible.value = false
      }
      /**
       * @name: 弹窗表单提交
       * @description: 弹窗表单提交方法
       * @return {*}
       */
      function handelConfirm(){
        ${t.formRef}.value.validate((valid) => {
          if (!valid) return
          // TODO 提交表单

          close()
          // 回调父级组件
          emit('confirm')
        })
      }
    `:d+=`
    /**
     * @name: 表单提交
     * @description: 表单提交方法
     * @return {*}
     */
    function submitForm() {
      ${t.formRef}.value.validate((valid) => {
        if (!valid) return
        // TODO 提交表单
      })
    }
    /**
     * @name: 表单重置
     * @description: 表单重置方法
     * @return {*}
     */
    function resetForm() {
      ${t.formRef}.value.resetFields()
    }
    `,d}const le={"el-rate":".el-rate{display: inline-block; vertical-align: text-top;}","el-upload":".el-upload__tip{line-height: 1.2;}"};function X(t,e){const o=le[e.tag];o&&t.indexOf(o)===-1&&t.push(o),e.children&&e.children.forEach(i=>X(t,i))}function re(t){const e=[];return t.fields.forEach(o=>X(e,o)),e.join(`
`)}const ce={class:"container"},de={class:"left-board"},pe={class:"logo-wrapper"},ue={class:"logo"},$e=["src"],me={class:"components-list"},fe={class:"components-title"},ve=["onClick"],he={class:"components-body"},ge={class:"components-title"},be=["onClick"],ye={class:"components-body"},we={class:"components-title"},xe=["onClick"],_e={class:"components-body"},Me={class:"center-board"},Ce={class:"action-bar"},ke={class:"empty-info"},Ve={__name:"index",setup(t){Ft();const e=w(S),{proxy:o}=gt(),i=w(!1),a=w(!1),l=w(""),c=w(100),r=w(S[0]),d=w(S[0].formId),f=w(null),g=w({}),u=w(Et);let C,z;function _(s){r.value=s,d.value=s.formId}function Y(){i.value=!0,a.value=!1,l.value="copy"}function Z(){i.value=!0,a.value=!0,l.value="download"}function tt(){o.$modal.confirm("确定要清空所有组件吗？","提示",{type:"warning"}).then(()=>{c.value=100,e.value=[],Vt()})}function F(s,n){s.from!==s.to&&(r.value=z,d.value=c.value)}function V(s){const n=I(s);e.value.push(n),_(n)}function I(s){const n=JSON.parse(JSON.stringify(s));return n.formId=++c.value,n.span=u.value.span,n.renderKey=+new Date,n.layout||(n.layout="colFormItem"),n.layout==="colFormItem"?(n.vModel=`field${c.value}`,n.placeholder!==void 0&&(n.placeholder+=n.label),z=n):n.layout==="rowFormItem"&&(delete n.label,n.componentName=`row${c.value}`,n.gutter=u.value.gutter,z=n),z}function et(s,n){let $=JSON.parse(JSON.stringify(s));$=U($),n.push($),_($)}function U(s){return s.formId=++c.value,s.renderKey=+new Date,s.layout==="colFormItem"?s.vModel=`field${c.value}`:s.layout==="rowFormItem"&&(s.componentName=`row${c.value}`),Array.isArray(s.children)&&(s.children=s.children.map(n=>U(n))),s}function ot(s,n){n.splice(s,1),L(()=>{const $=e.value.length;$&&_(e.value[$-1])})}function it(s){s=I(s),s.vModel=r.value.vModel,s.formId=d.value,s.span=r.value.span,delete r.value.tag,delete r.value.tagIcon,delete r.value.document,Object.keys(s).forEach(n=>{r.value[n]!==void 0&&typeof r.value[n]==typeof s[n]&&(s[n]=r.value[n])}),r.value=s,P(s,e.value)}function P(s,n){const $=n.findIndex(M=>M.formId===d.value);$>-1?n.splice($,1,s):n.forEach(M=>{Array.isArray(M.children)&&P(s,M.children)})}function at(s){f.value=s,L(()=>{switch(l.value){case"copy":st();break;case"download":nt(s);break}})}function nt(s){const n=T(),$=new Blob([n],{type:"text/plain;charset=utf-8"});ht.saveAs($,s.fileName)}function st(s){document.getElementById("copyNode").click()}function lt(){g.value={fields:JSON.parse(JSON.stringify(e.value)),...u.value}}function T(){const{type:s}=f.value;lt();const n=Jt(Yt(g.value,s)),$=Bt(Qt(g.value,s)),M=Ut(re(g.value));return kt.html($+n+M,Nt.html)}G(()=>r.value.label,(s,n)=>{r.value.placeholder===void 0||!r.value.tag||C!==d.value||(r.value.placeholder=r.value.placeholder.replace(n,"")+s)}),G(d,s=>{C=s},{immediate:!0});let j=null;return bt(()=>{j=new Ct("#copyNode",{text:s=>{const n=T();return dt({title:"成功",message:"代码已复制到剪切板，可粘贴。",type:"success"}),n}}),j.on("error",s=>{o.$modal.msgError("代码复制失败")})}),yt(()=>{j.destroy()}),(s,n)=>{const $=vt,M=pt,B=ut,rt=mt,ct=$t;return O(),E("div",ce,[h("div",de,[h("div",pe,[h("div",ue,[h("img",{src:p(ft),alt:"logo"},null,8,$e),n[1]||(n[1]=x(" Form Generator ",-1))])]),m(M,{class:"left-scrollbar"},{default:y(()=>[h("div",me,[h("div",fe,[m($,{"icon-class":"component"}),n[2]||(n[2]=x("输入型组件 ",-1))]),m(p(D),{class:"components-draggable",list:p(St),group:{name:"componentsGroup",pull:"clone",put:!1},clone:I,draggable:".components-item",sort:!1,onEnd:F,"item-key":"label"},{item:y(({element:v,index:k})=>[(O(),E("div",{key:k,class:"components-item",onClick:K=>V(v)},[h("div",he,[m($,{"icon-class":v.tagIcon},null,8,["icon-class"]),x(" "+J(v.label),1)])],8,ve))]),_:1},8,["list"]),h("div",ge,[m($,{"icon-class":"component"}),n[3]||(n[3]=x("选择型组件 ",-1))]),m(p(D),{class:"components-draggable",list:p(zt),group:{name:"componentsGroup",pull:"clone",put:!1},clone:I,draggable:".components-item",sort:!1,onEnd:F,"item-key":"label"},{item:y(({element:v,index:k})=>[(O(),E("div",{key:k,class:"components-item",onClick:K=>V(v)},[h("div",ye,[m($,{"icon-class":v.tagIcon},null,8,["icon-class"]),x(" "+J(v.label),1)])],8,be))]),_:1},8,["list"]),h("div",we,[m($,{"icon-class":"component"}),n[4]||(n[4]=x(" 布局型组件 ",-1))]),m(p(D),{class:"components-draggable",list:p(It),group:{name:"componentsGroup",pull:"clone",put:!1},clone:I,draggable:".components-item",sort:!1,onEnd:F,"item-key":"label"},{item:y(({element:v,index:k})=>[(O(),E("div",{key:k,class:"components-item",onClick:K=>V(v)},[h("div",_e,[m($,{"icon-class":v.tagIcon},null,8,["icon-class"]),x(" "+J(v.label),1)])],8,xe))]),_:1},8,["list"])])]),_:1})]),h("div",Me,[h("div",Ce,[m(B,{icon:"Download",type:"primary",text:"",onClick:Z},{default:y(()=>[...n[5]||(n[5]=[x(" 导出vue文件 ",-1)])]),_:1}),m(B,{class:"copy-btn-main",icon:"DocumentCopy",type:"primary",text:"",onClick:Y},{default:y(()=>[...n[6]||(n[6]=[x(" 复制代码 ",-1)])]),_:1}),m(B,{class:"delete-btn",icon:"Delete",text:"",onClick:tt,type:"danger"},{default:y(()=>[...n[7]||(n[7]=[x(" 清空 ",-1)])]),_:1})]),m(M,{class:"center-scrollbar"},{default:y(()=>[m(ct,{class:"center-board-row",gutter:p(u).gutter},{default:y(()=>[m(rt,{size:p(u).size,"label-position":p(u).labelPosition,disabled:p(u).disabled,"label-width":p(u).labelWidth+"px"},{default:y(()=>[m(p(D),{class:"drawing-board",list:p(e),animation:340,group:"componentsGroup","item-key":"label"},{item:y(({element:v,index:k})=>[(O(),wt(p(Rt),{key:v.renderKey,"drawing-list":p(e),element:v,index:k,"active-id":p(d),"form-conf":p(u),onActiveItem:_,onCopyItem:et,onDeleteItem:ot},null,8,["drawing-list","element","index","active-id","form-conf"]))]),_:1},8,["list"]),xt(h("div",ke," 从左侧拖入或点选组件进行表单设计 ",512),[[_t,!p(e).length]])]),_:1},8,["size","label-position","disabled","label-width"])]),_:1},8,["gutter"])]),_:1})]),m(p(Ot),{"active-data":p(r),"form-conf":p(u),"show-field":!!p(e).length,onTagChange:it},null,8,["active-data","form-conf","show-field"]),m(p(At),{modelValue:p(i),"onUpdate:modelValue":n[0]||(n[0]=v=>Mt(i)?i.value=v:null),title:"选择生成类型",showFileName:p(a),onConfirm:at},null,8,["modelValue","showFileName"]),n[8]||(n[8]=h("input",{id:"copyNode",type:"hidden"},null,-1))])}}};export{Ve as default};
