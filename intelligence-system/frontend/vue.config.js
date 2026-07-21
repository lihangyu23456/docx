module.exports = {
  devServer: {
    port: 8080,
    client: {
      overlay: {
        errors: true,
        warnings: false,
        runtimeErrors: error => {
          const message = error && error.message ? error.message : String(error || '')
          return !message.includes('ResizeObserver loop completed with undelivered notifications')
        }
      }
    },
    proxy: {
      '/intelligence': {
        target: 'http://localhost:8088',
        changeOrigin: true
      }
    }
  },
  chainWebpack: config => {
    config.plugin('html').tap(args => {
      args[0].title = 'Intelligence System'
      return args
    })
  }
}
