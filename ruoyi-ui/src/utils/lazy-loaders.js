let echartsPromise
let xlsxPromise
let pdfjsPromise
let docxPromise

export function getEcharts() {
  if (!echartsPromise) {
    echartsPromise = import('echarts')
  }
  return echartsPromise
}

export function getXlsx() {
  if (!xlsxPromise) {
    xlsxPromise = import('xlsx')
  }
  return xlsxPromise
}

export function getPdfjs() {
  if (!pdfjsPromise) {
    pdfjsPromise = import('pdfjs-dist')
  }
  return pdfjsPromise
}

export function getDocxRenderAsync() {
  if (!docxPromise) {
    docxPromise = import('docx-preview').then((mod) => mod.renderAsync)
  }
  return docxPromise
}
