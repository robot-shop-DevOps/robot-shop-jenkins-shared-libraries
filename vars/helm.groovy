import org.robot.shop.HelperFunctions

def call(Map helm) {
    def release         = helm.release
    def namespace       = helm.namespace
    def ecrUrl          = helm.ecrUrl
    def imageName       = helm.imageName
    def imageTag        = helm.imageTag
    def chartPath

    stage('Validate helm charts') {
        chartPath = HelperFunctions.findChartPath()
        env.chart_path = chartPath

        sh HelperFunctions.lintChart(chartPath)
    }

    stage('Deploy with helm') {
        steps {
            HelperFunctions.deployHelmChart([
                chartPath = chartPath
                release   = release
                namespace = namespace
                ecrUrl    = ecrUrl
                imageName = imageName
                imageTag  = imageTag
            ])
        }
    }

    stage('Verify Deployment') {
        steps {
            HelperFunctions.verifyHelmDeployment([
                namespace       = namespace
                release         = release
            ])
        }
    }
}