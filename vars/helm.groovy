import org.robot.shop.HelmFunctions

def call(Map helm) {
    def release   = helm.release
    def namespace = helm.namespace
    def ecrUrl    = helm.ecrUrl
    def imageName = helm.imageName
    def imageTag  = helm.imageTag
    def chartPath

    stage('Validate helm charts') {
        chartPath = HelmFunctions.findChartPath()
        env.chart_path = chartPath

        sh HelmFunctions.lintChart(chartPath)
    }

    stage('Deploy with helm') {
        sh HelmFunctions.deployHelmChart([
            chartPath = chartPath
            release   = release
            namespace = namespace
            ecrUrl    = ecrUrl
            imageName = imageName
            imageTag  = imageTag
        ])
    }
}