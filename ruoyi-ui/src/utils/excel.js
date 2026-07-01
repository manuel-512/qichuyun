import { getXlsx } from '@/utils/lazy-loaders'

/**
 * Excel工具类
 */
class ExcelUtil {
  /**
   * 导入Excel文件
   * @param {File} file - Excel文件
   * @returns {Promise} 解析后的数据
   */
  static importExcel(file) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = async (e) => {
        try {
          const XLSX = await getXlsx()
          const data = new Uint8Array(e.target.result)
          const workbook = XLSX.read(data, { type: 'array' })
          const firstSheet = workbook.Sheets[workbook.SheetNames[0]]
          const jsonData = XLSX.utils.sheet_to_json(firstSheet)
          resolve(jsonData)
        } catch (error) {
          reject(error)
        }
      }
      reader.onerror = reject
      reader.readAsArrayBuffer(file)
    })
  }

  /**
   * 导出Excel文件
   * @param {Array} data - 数据数组
   * @param {String} fileName - 文件名
   */
  static async exportExcel(data, fileName = 'export.xlsx') {
    const XLSX = await getXlsx()
    const worksheet = XLSX.utils.json_to_sheet(data)
    const workbook = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(workbook, worksheet, 'Sheet1')
    XLSX.writeFile(workbook, fileName)
  }

  /**
   * 识别Excel单元格颜色
   * @param {File} file - Excel文件
   * @returns {Promise} 包含颜色信息的数据
   */
  static importWithColors(file) {
    return new Promise((resolve, reject) => {
      const reader = new FileReader()
      reader.onload = async (e) => {
        try {
          const XLSX = await getXlsx()
          const data = new Uint8Array(e.target.result)
          const workbook = XLSX.read(data, { type: 'array', cellStyles: true })
          const firstSheet = workbook.Sheets[workbook.SheetNames[0]]
          const jsonData = XLSX.utils.sheet_to_json(firstSheet, { header: 1 })

          const result = jsonData.map((row, rowIndex) => {
            return row.map((cell, colIndex) => {
              const cellAddress = XLSX.utils.encode_cell({ r: rowIndex, c: colIndex })
              const cellObj = firstSheet[cellAddress]
              return {
                value: cell,
                color: cellObj?.s?.fgColor?.rgb || null
              }
            })
          })
          resolve(result)
        } catch (error) {
          reject(error)
        }
      }
      reader.onerror = reject
      reader.readAsArrayBuffer(file)
    })
  }
}

export default ExcelUtil
